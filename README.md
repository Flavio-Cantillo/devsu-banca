# Devsu Banca

Dos microservicios para la prueba técnica Backend de Devsu. `ms-clientes` administra a las personas y clientes;
`ms-cuentas` maneja las cuentas, los movimientos y el estado de cuenta. No se llaman entre sí por HTTP: cuando un
cliente cambia, `ms-clientes` publica un evento en Kafka y `ms-cuentas` actualiza su propia copia del cliente.

| Servicio | Puerto | Se encarga de | Base de datos |
|---|---|---|---|
| `ms-clientes` | 8081 | Personas y clientes | `clientes_db` |
| `ms-cuentas` | 8082 | Cuentas, movimientos y reportes | `cuentas_db` |

**Tecnologías:** Java 21, Spring Boot 3.5, Spring Data JPA, PostgreSQL 16, Kafka 3.9 (KRaft), Docker Compose,
JUnit 5, Mockito, AssertJ, H2, Karate, JaCoCo y OpenAPI.

---

## Cómo ejecutarlo

Se necesita Docker con Compose v2 y tener libres los puertos 5432, 29092, 8081 y 8082.

```bash
docker compose up -d --build
docker compose ps
```

Cuando los cuatro servicios aparecen como `healthy`, ya se puede usar. La primera vez tarda bastante (puede pasar
de 10 minutos) porque descarga las imágenes y las dependencias de Maven; después usa la caché.

| | Clientes | Cuentas |
|---|---|---|
| API | http://localhost:8081/api/clientes | http://localhost:8082/api/cuentas |
| Swagger | http://localhost:8081/swagger-ui.html | http://localhost:8082/swagger-ui.html |
| Salud | `/actuator/health` | `/actuator/health` |

Para probar los casos de uso del enunciado, se importa `postman/Devsu-Banca.postman_collection.json` en Postman y
se ejecuta completa con el **Collection Runner**, en orden. También se puede correr desde la terminal con Newman
(requiere Node.js):

```bash
npx newman run postman/Devsu-Banca.postman_collection.json
```

Los números de cuenta del enunciado no se pueden repetir, así que para volver a correr la colección hay que empezar
con la base vacía:

```bash
docker compose down -v && docker compose up -d --build
```

### Ejecutar los servicios fuera de Docker

Para depurar, se pueden levantar solo PostgreSQL y Kafka en Docker y los servicios con Maven:

```bash
docker compose up -d postgres kafka
mvn -pl ms-clientes spring-boot:run
mvn -pl ms-cuentas spring-boot:run
```

Por defecto se conectan a `localhost:5432` y `localhost:29092`. Se puede cambiar con las variables `DB_URL`,
`DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `APP_ZONA_HORARIA` y `JPA_DDL_AUTO` (por defecto `validate`).

---

## Recorrido por los casos de uso

La colección de Postman usa los mismos datos del enunciado. Esto es lo que hace el sistema en cada paso:

| Paso | Petición | Qué pasa | Resultado |
|---|---|---|---|
| 1 | Crear a Jose Lema, Marianela Montalvo y Juan Osorio | `ms-clientes` guarda la persona y el cliente (herencia JOINED), con la contraseña como hash BCrypt. Al confirmar la transacción publica `CLIENTE_CREADO` | `201` con el `clienteId` |
| | | `ms-cuentas` recibe el evento y guarda al cliente en `cliente_referencia` | El cliente ya puede tener cuentas |
| 2 y 3 | Crear las cuentas 478758, 225487, 495878, 496825 y 585545 | `ms-cuentas` valida al titular con su copia local, sin consultar a `ms-clientes` | `201` |
| 4 | Retiro de 575, depósito de 600, depósito de 150 y retiro de 540 | Se bloquea la cuenta mientras se aplica el movimiento, y cada movimiento guarda el saldo que deja | Saldos: 1425, 700, 150 y 0 |
| | Retiro de 1000 en la cuenta 495878 (saldo 150) | La cuenta rechaza el retiro y el saldo no cambia | `422` "Saldo no disponible" |
| | El mismo pago enviado dos veces con el mismo `Idempotency-Key` | La segunda vez se devuelve el movimiento ya registrado | Un solo débito y el header `Idempotent-Replayed: true` |
| 5 | Estado de cuenta de Marianela en febrero de 2022 | Se consultan sus cuentas, los movimientos del rango y el saldo de cada cuenta al cierre | Mismo formato que el "Ejemplo Json" del enunciado |

Después la colección prueba el resto de operaciones y algunos errores. En total son 35 peticiones y 60 aserciones.

---

## Comunicación entre servicios

```
  POST/PUT/PATCH/DELETE /api/clientes
                 │
        ┌────────▼────────┐   commit en clientes_db
        │   ms-clientes   │ ─────────────────────────┐
        └─────────────────┘                          │ AFTER_COMMIT
                                                     ▼
                         Kafka  clientes.eventos  (3 particiones, clave = clienteId)
                                                     │
   ┌──────────────────────────┐                      │
   │        ms-cuentas        │ ◄────────────────────┘
   │    cliente_referencia    │
   │        (réplica)         │ ── sin éxito tras ~1 min ──► clientes.eventos.DLT
   └────────────▲─────────────┘
                │
  /api/cuentas  /api/movimientos  /api/reportes
```

- El evento se publica con `@TransactionalEventListener(AFTER_COMMIT)`, es decir, solo después de que la
  transacción se confirma. Si hubo rollback, no se publica nada.
- Cada evento lleva los datos completos del cliente (sin la contraseña) y `ms-cuentas` los guarda tal como llegan.
  Si el mismo evento llega dos veces, el resultado es el mismo.
- La clave del mensaje es el `clienteId`, así que todos los eventos de un cliente van a la misma partición y se
  leen en orden. Aun así, dos cambios casi simultáneos podrían enviarse invertidos, porque cada uno se publica
  después de su propio commit. Por eso `ms-cuentas` compara el `ocurridoEn` del evento con `ultimo_evento_en` y
  descarta el más antiguo, dejando un aviso en el log.
- Si un evento no se puede procesar, se reintenta con esperas de 1, 2, 4… hasta 32 s (cerca de un minuto en total).
  Si sigue fallando, se envía a `clientes.eventos.DLT` con la causa en los headers y el consumidor sigue con el
  siguiente mensaje. Un mensaje que no es JSON válido va directo al DLT, sin reintentos.
- Como la copia se actualiza de forma asíncrona, un cliente recién creado tarda unos milisegundos en llegar a
  `ms-cuentas`. Si se le intenta abrir una cuenta antes, la respuesta es `404` con el mensaje
  "(si se acaba de crear, reintente en unos segundos)".

---

## Comportamiento ante fallos y casos límite

**Dos movimientos sobre la misma cuenta al mismo tiempo.** El segundo espera a que termine el primero
(`SELECT … FOR UPDATE`) y trabaja con el saldo actualizado. Se probó con 20 retiros simultáneos de 100 sobre una
cuenta con 1000: 10 se aprobaron, 10 recibieron "Saldo no disponible" y el saldo final quedó en 0. Además, la
cuenta tiene `@Version` y la tabla un `CHECK (saldo_disponible >= 0)` como respaldo.

**Una cuenta bloqueada por mucho tiempo.** La espera máxima es de 5 s (`lock_timeout` del usuario `cuentas_app`,
configurado en `BaseDatos.sql`). Si se supera, la API responde `409` para que el cliente reintente.

**Un pago reintentado.** Si la aplicación del cliente no recibe respuesta y reintenta con el mismo
`Idempotency-Key`, recibe el movimiento original y no se debita dos veces. Si usa esa clave para una operación
distinta, recibe `409`.

**Montos con más de dos decimales.** Se rechazan con `400`. El dinero se maneja con `BigDecimal` y `NUMERIC(15,2)`,
y no se redondea automáticamente para no generar descuadres.

**Kafka caído.** La creación de clientes sigue funcionando y responde `201` en unos 0,1 s. El productor
(`acks=all`, idempotente) reintenta el envío hasta 15 s (`delivery.timeout.ms`). Se probó con
`docker compose stop kafka`:

| Si Kafka vuelve… | Resultado |
|---|---|
| antes de 15 s | El evento se entrega y el cliente aparece en `cliente_referencia` |
| después de 15 s | El cliente queda en `clientes_db`, pero el evento se pierde y queda en el log: `No se pudo publicar el evento CLIENTE_CREADO clienteId=…` |

Para no perder eventos en ese caso haría falta un Transactional Outbox; está en los pendientes.

**`ms-clientes` caído.** `ms-cuentas` sigue funcionando con su copia de los clientes. Se probó con
`docker compose stop ms-clientes`:

| Operación en `ms-cuentas` | Resultado |
|---|---|
| Crear una cuenta para un cliente ya replicado | `201` |
| Depositar 250 y retirar 50 | `201`; el saldo pasa a 250 y luego a 200 |
| Retirar 1000 | `422` "Saldo no disponible" |
| Estado de cuenta | `200` con los dos movimientos |

Con `docker compose start ms-clientes` el servicio vuelve a quedar `healthy`.

**Una entidad que no coincide con la base.** El esquema se define solo en `BaseDatos.sql` y Hibernate arranca con
`ddl-auto=validate`. Si algo no coincide, el servicio no inicia, así el error se ve al desplegar y la aplicación
nunca modifica las tablas.

---

## Decisiones de diseño

| Decisión | Motivo | Costo |
|---|---|---|
| Saldo insuficiente responde `422` con "Saldo no disponible" | La solicitud está bien formada, pero el negocio la rechaza; `400` queda para datos inválidos. No se muestra el saldo | Algunos clientes de API esperan `400` |
| Publicar el evento después del commit, sin outbox | Es simple y nunca se publica un cambio revertido | Si Kafka está caído más de 15 s, el evento se pierde (queda en el log) |
| Bloqueo pesimista al registrar movimientos | No se pierde ningún movimiento simultáneo ni falla por conflicto | Los movimientos de una misma cuenta se procesan uno a la vez |
| Copia local de los clientes en `ms-cuentas` | `ms-cuentas` no depende de que `ms-clientes` esté disponible | Unos milisegundos de desfase al crear un cliente |
| Movimientos inmutables (solo cambia la descripción) | Un registro contable no se edita; se corrige con otro movimiento | Un error se corrige con un movimiento compensatorio |
| Las cuentas se desactivan, no se eliminan | Sus movimientos siguen asociados | `DELETE` de una cuenta responde `405` |
| Baja lógica de clientes | Se conserva el historial y las cuentas siguen apuntando a su titular | El registro no se borra |
| La identificación no se puede cambiar | Es un dato KYC | Cambiarla requiere otro proceso |
| Contraseña con BCrypt; nunca se devuelve ni va en los eventos | No queda expuesta | BCrypt acepta hasta 72 bytes: con tildes o "ñ", una contraseña de menos de 72 caracteres puede rechazarse (`422`) |
| `saldo_inicial` y `saldo_disponible` en columnas separadas | El reporte necesita el saldo de apertura | Una columna más |
| `Clock` inyectable con zona `America/Guayaquil` y precisión de microsegundos | Las fechas no dependen del servidor, las pruebas controlan el tiempo y la fecha devuelta coincide con la guardada | El código debe pedir la hora con `now(clock)`, nunca con `now()` |

---

## API

Todas las rutas empiezan con `/api` y los errores siguen el formato **Problem Details (RFC 9457)**.

### ms-clientes (8081)

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| POST | `/clientes` | Crear | 201, 400, 409, 422 |
| GET | `/clientes?pagina=0&tamano=20` | Listar | 200 |
| GET | `/clientes/{clienteId}` | Consultar | 200, 404 |
| PUT | `/clientes/{clienteId}` | Reemplazar los datos | 200, 400, 404, 409, 422 |
| PATCH | `/clientes/{clienteId}` | Cambiar solo los campos enviados | 200, 400, 404, 422 |
| DELETE | `/clientes/{clienteId}` | Baja lógica | 204, 404 |

### ms-cuentas (8082)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/cuentas` | Crear con `numeroCuenta`, `tipoCuenta`, `saldoInicial`, `estado` y `clienteId` |
| GET | `/cuentas?clienteId=&pagina=&tamano=` | Listar, con filtro opcional por cliente |
| GET | `/cuentas/{numeroCuenta}` | Consultar |
| PUT | `/cuentas/{numeroCuenta}` | Cambiar tipo y estado |
| PATCH | `/cuentas/{numeroCuenta}` | Cambio parcial (por ejemplo, desactivar) |
| POST | `/movimientos` | Registrar un movimiento; header opcional `Idempotency-Key` |
| GET | `/movimientos?numeroCuenta=&pagina=&tamano=` | Listar, del más reciente al más antiguo |
| GET | `/movimientos/{id}` | Consultar |
| PUT / PATCH | `/movimientos/{id}` | Cambiar la descripción |
| GET | `/reportes?fecha=desde,hasta&cliente={clienteId}` | Estado de cuenta (F4) |

El valor del movimiento lleva signo: positivo para depósitos y negativo para retiros. El tipo, la fecha y el saldo
resultante los calcula el servidor.

```json
POST /api/movimientos
{ "numeroCuenta": "478758", "valor": -575, "descripcion": "Retiro cajero" }
```

Si el saldo no alcanza (F3):

```json
{
  "type": "about:blank",
  "title": "Unprocessable Entity",
  "status": 422,
  "detail": "Saldo no disponible",
  "instance": "/api/movimientos"
}
```

### Estado de cuenta (F4)

```
GET /api/reportes?fecha=2022-02-01,2022-02-28&cliente={clienteId}
```

`fecha` es un rango en formato ISO-8601 que incluye ambas fechas. Si se envía una sola fecha, el reporte cubre ese
día. El rango máximo es de 366 días.

```json
{
  "cliente": "Marianela Montalvo",
  "desde": "2022-02-01",
  "hasta": "2022-02-28",
  "cuentas": [
    { "Numero Cuenta": "225487", "Tipo": "Corriente", "Saldo Apertura": 100.00, "Estado": true, "Saldo Disponible": 700.00 },
    { "Numero Cuenta": "496825", "Tipo": "Ahorros", "Saldo Apertura": 540.00, "Estado": true, "Saldo Disponible": 0.00 }
  ],
  "movimientos": [
    { "Fecha": "10/2/2022", "Cliente": "Marianela Montalvo", "Numero Cuenta": "225487", "Tipo": "Corriente",
      "Saldo Inicial": 100.00, "Estado": true, "Movimiento": 600.00, "Saldo Disponible": 700.00 },
    { "Fecha": "10/2/2022", "Cliente": "Marianela Montalvo", "Numero Cuenta": "496825", "Tipo": "Ahorros",
      "Saldo Inicial": 540.00, "Estado": true, "Movimiento": -540.00, "Saldo Disponible": 0.00 }
  ]
}
```

- `movimientos` tiene una fila por movimiento con los mismos campos del ejemplo del enunciado. `Saldo Inicial` es el
  saldo justo antes del movimiento, así que en cada fila se cumple `Saldo Inicial + Movimiento = Saldo Disponible`,
  aunque la cuenta tenga varios movimientos en el rango.
- `cuentas` incluye todas las cuentas del cliente, aunque no tengan movimientos en el rango. `Saldo Disponible` es
  el saldo al cierre del rango, no el actual: un reporte de febrero muestra los saldos de febrero. El saldo de
  apertura se llama `Saldo Apertura` para no confundirlo con el `Saldo Inicial` de las filas.
- El reporte siempre hace tres consultas, sin importar la cantidad de movimientos, y usa el índice
  `(cuenta_id, fecha, id)`.

### Errores

Todas las respuestas de error incluyen `status`, `title` y `detail` en español. Cuando falla la validación de
campos se agrega `errores`, con un mensaje por cada campo o parámetro (por ejemplo `tamano` o el header
`Idempotency-Key`).

| HTTP | Cuándo ocurre |
|---|---|
| 400 | Campos inválidos (obligatorios, longitudes, menor de edad, más de 2 decimales), JSON mal formado o parámetro con formato incorrecto (por ejemplo, `fecha` que no es ISO-8601) |
| 404 | No existe el cliente, la cuenta o el movimiento, o el cliente todavía no llegó a `ms-cuentas` |
| 405 | Método no permitido (por ejemplo, `DELETE` de una cuenta) |
| 409 | Identificación o número de cuenta repetido, `Idempotency-Key` usada en otra operación, cuenta modificada al mismo tiempo por otra operación (`@Version`) o bloqueo de más de 5 s (`lock_timeout`) |
| 422 | Reglas de negocio: "Saldo no disponible", cuenta o cliente inactivo, movimiento en cero, rango de fechas inválido o mayor a 366 días, cambio de identificación o contraseña demasiado larga |
| 500 | Error inesperado; la respuesta no muestra detalles internos, que quedan en el log |

---

## Pruebas

```bash
mvn verify
```

Se ejecuta desde la raíz con JDK 21 y Maven 3.9 o superior. Si hay varios JDK instalados, `JAVA_HOME` debe apuntar
al 21. No hace falta Docker, PostgreSQL ni Kafka: las pruebas de integración usan H2 en modo PostgreSQL y, en
`ms-clientes`, un `KafkaTemplate` simulado.

El resultado son **42 pruebas JUnit en verde**: 14 en `ms-clientes` y 28 en `ms-cuentas`. Una de ellas ejecuta
los 14 escenarios de Karate.

| Clase | Tipo | Qué prueba |
|---|---|---|
| `ms-clientes/.../domain/model/ClienteTest` | Unitaria (F5) | Reglas del cliente: herencia, validaciones, estados y baja lógica |
| `ms-clientes/.../integration/ClienteApiIntegrationTest` | Integración (F6) | CRUD por HTTP, errores 400, 404 y 409, y eventos: uno por cada cambio confirmado, con el `clienteId` como clave, sin contraseña y ninguno si hay rollback |
| `ms-cuentas/.../domain/model/CuentaTest` | Unitaria | F2 y F3: depósitos, retiros, "Saldo no disponible" sin modificar el saldo, cuenta inactiva y valores inválidos |
| `ms-cuentas/.../application/service/MovimientoServiceTest` | Unitaria | Registro de movimientos con Mockito: depósito, retiro, saldo insuficiente, cuenta inexistente, idempotencia y cuenta inactiva; verifica que la cuenta siempre se lee con bloqueo |
| `ms-cuentas/.../adapter/in/messaging/ClienteEventosListenerTest` | Unitaria | Consumidor de Kafka: un evento válido actualiza la copia del cliente; un JSON inválido lanza `MensajeInvalidoException` y va al DLT |
| `ms-cuentas/.../integration/CasosDeUsoIntegrationTest` | Integración (F6) | Casos de uso 2 a 5 por HTTP: cuentas, movimientos, F3, idempotencia, reporte y errores |
| `ms-cuentas/.../integration/ConcurrenciaYEventosIntegrationTest` | Integración | 20 retiros simultáneos (10 aprobados y saldo final 0) y un evento atrasado que no reemplaza a uno más reciente |
| `ms-cuentas/.../integration/CasosDeUsoKarateTest` y `src/test/resources/karate/casos-de-uso.feature` | Karate | Casos de uso 2 a 5, F3, idempotencia y estado de cuenta, escritos en Gherkin |

Karate levanta `ms-cuentas` en un puerto aleatorio con H2 y genera un reporte HTML en
`ms-cuentas/target/karate-reports`.

Cobertura medida con JaCoCo (reporte en `*/target/site/jacoco/index.html`):

| Servicio | Líneas | Ramas |
|---|---|---|
| `ms-clientes` | 87,6 % | 61,7 % |
| `ms-cuentas` | 87,3 % | 62,7 % |

El sistema completo (los dos servicios con Kafka y PostgreSQL) se prueba con la colección de Postman sobre Docker:
35 peticiones y 60 aserciones.

---

## Rendimiento y escalabilidad

- No hay consultas N+1: los movimientos se cargan con `join fetch` y los titulares de las cuentas en lote.
- Los listados son paginados (máximo 100 por página), `open-in-view` está desactivado, las consultas usan
  transacciones de solo lectura y el pool de HikariCP es configurable.
- Los servicios no guardan estado, así que se pueden levantar varias instancias detrás de un balanceador.
- El tópico tiene 3 particiones por `clienteId`: hasta 3 consumidores pueden trabajar en paralelo sin perder el
  orden de cada cliente.
- Cada servicio tiene su propia base de datos y puede escalar por separado.
- Los tiempos de espera están acotados (conexión a la base, bloqueo de 5 s y productor de Kafka). Hay health checks
  de `liveness` y `readiness`, reinicio automático y apagado ordenado.

---

## Limitaciones y pendientes

La cuenta no guarda su fecha de apertura. Por eso aparece, con su saldo de apertura, en reportes de periodos
anteriores a su creación.

Fuera del alcance de la prueba, pero necesarios para producción:

- Transactional Outbox, para no perder eventos cuando Kafka está caído.
- Un proceso o una alerta para reprocesar los mensajes del DLT.
- Autenticación con OAuth2 o JWT.
- Migraciones con Flyway.
- Métricas con Prometheus y trazas con OpenTelemetry.

---

## Entregables

| Entregable | Ubicación |
|---|---|
| Script de base de datos | `BaseDatos.sql` |
| Colección de Postman | `postman/Devsu-Banca.postman_collection.json` |
| Despliegue | `docker-compose.yml` y un `Dockerfile` por microservicio |
| Pruebas unitarias y de integración | `ms-clientes/src/test` y `ms-cuentas/src/test` |
