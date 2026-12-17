package com.devsu.banca.cuentas.integration;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelojFijoConfig.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CasosDeUsoIntegrationTest {

    private static final String JOSE = "c1a2b3c4-0000-0000-0000-000000000001";
    private static final String MARIANELA = "c1a2b3c4-0000-0000-0000-000000000002";
    private static final String JUAN = "c1a2b3c4-0000-0000-0000-000000000003";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SincronizarClienteUseCase sincronizar;

    @BeforeEach
    void clientesReplicados() {
        sincronizar.aplicar(evento(JOSE, "Jose Lema", "1712345678"));
        sincronizar.aplicar(evento(MARIANELA, "Marianela Montalvo", "1709876543"));
        sincronizar.aplicar(evento(JUAN, "Juan Osorio", "1700000001"));
    }

    private static ClienteEvento evento(String clienteId, String nombre, String identificacion) {
        return new ClienteEvento("CLIENTE_CREADO", clienteId, nombre, identificacion, true, Instant.now());
    }

    private void crearCuenta(String numero, String tipo, String saldo, String clienteId) throws Exception {
        mvc.perform(post("/api/cuentas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroCuenta":"%s","tipoCuenta":"%s","saldoInicial":%s,"estado":true,"clienteId":"%s"}
                        """.formatted(numero, tipo, saldo, clienteId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/cuentas/" + numero))
                .andExpect(jsonPath("$.saldoDisponible").value(Double.parseDouble(saldo)));
    }

    private void movimiento(String numero, String valor, double saldoEsperado) throws Exception {
        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroCuenta":"%s","valor":%s}
                        """.formatted(numero, valor)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(saldoEsperado));
    }

    @Test
    @Order(1)
    void casos2y3CreacionDeCuentas() throws Exception {
        crearCuenta("478758", "AHORROS", "2000", JOSE);
        crearCuenta("225487", "CORRIENTE", "100", MARIANELA);
        crearCuenta("495878", "AHORROS", "0", JUAN);
        crearCuenta("496825", "AHORROS", "540", MARIANELA);
        crearCuenta("585545", "CORRIENTE", "1000", JOSE);

        mvc.perform(get("/api/cuentas").param("clienteId", JOSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.contenido[0].cliente").value("Jose Lema"));
    }

    @Test
    @Order(2)
    void caso4MovimientosActualizanElSaldo() throws Exception {
        movimiento("478758", "-575", 1425.0);
        movimiento("225487", "600", 700.0);
        movimiento("495878", "150", 150.0);
        movimiento("496825", "-540", 0.0);

        mvc.perform(get("/api/cuentas/{numero}", "496825"))
                .andExpect(jsonPath("$.saldoDisponible").value(0.0))
                .andExpect(jsonPath("$.saldoInicial").value(540.0));
    }

    @Test
    @Order(3)
    void f3SaldoNoDisponibleResponde422ConElMensajeDelEnunciado() throws Exception {
        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"495878\",\"valor\":-1000}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"));

        mvc.perform(get("/api/cuentas/{numero}", "495878"))
                .andExpect(jsonPath("$.saldoDisponible").value(150.0));
    }

    @Test
    @Order(4)
    void idempotencyKeyEvitaDebitosDuplicados() throws Exception {
        String cuerpo = "{\"numeroCuenta\":\"585545\",\"valor\":-100}";
        mvc.perform(post("/api/movimientos").header("Idempotency-Key", "retiro-585545-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(900.0));
        mvc.perform(post("/api/movimientos").header("Idempotency-Key", "retiro-585545-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.saldo").value(900.0));

        mvc.perform(get("/api/cuentas/{numero}", "585545"))
                .andExpect(jsonPath("$.saldoDisponible").value(900.0));
    }

    @Test
    @Order(5)
    void caso5EstadoDeCuentaConElFormatoDelEjemploJson() throws Exception {
        mvc.perform(get("/api/reportes").param("fecha", "2022-02-10").param("cliente", MARIANELA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cliente").value("Marianela Montalvo"))
                .andExpect(jsonPath("$.desde").value("2022-02-10"))
                .andExpect(jsonPath("$.hasta").value("2022-02-10"))
                .andExpect(jsonPath("$.cuentas", hasSize(2)))
                .andExpect(jsonPath("$.cuentas[0]['Numero Cuenta']").value("225487"))
                .andExpect(jsonPath("$.cuentas[0]['Saldo Apertura']").value(100.0))
                .andExpect(jsonPath("$.cuentas[0]['Saldo Inicial']").doesNotExist())
                .andExpect(jsonPath("$.cuentas[0]['Saldo Disponible']").value(700.0))
                .andExpect(jsonPath("$.cuentas[1]['Numero Cuenta']").value("496825"))
                .andExpect(jsonPath("$.cuentas[1]['Saldo Apertura']").value(540.0))
                .andExpect(jsonPath("$.cuentas[1]['Saldo Disponible']").value(0.0))
                .andExpect(jsonPath("$.movimientos", hasSize(2)))
                .andExpect(jsonPath("$.movimientos[0].Fecha").value("10/2/2022"))
                .andExpect(jsonPath("$.movimientos[0].Cliente").value("Marianela Montalvo"))
                .andExpect(jsonPath("$.movimientos[0]['Numero Cuenta']").value("225487"))
                .andExpect(jsonPath("$.movimientos[0].Tipo").value("Corriente"))
                .andExpect(jsonPath("$.movimientos[0]['Saldo Inicial']").value(100.0))
                .andExpect(jsonPath("$.movimientos[0].Estado").value(true))
                .andExpect(jsonPath("$.movimientos[0].Movimiento").value(600.0))
                .andExpect(jsonPath("$.movimientos[0]['Saldo Disponible']").value(700.0))
                .andExpect(jsonPath("$.movimientos[1]['Saldo Inicial']").value(540.0))
                .andExpect(jsonPath("$.movimientos[1].Movimiento").value(-540.0))
                .andExpect(jsonPath("$.movimientos[1]['Saldo Disponible']").value(0.0));
    }

    @Test
    @Order(6)
    void elEstadoDeCuentaIncluyeLasCuentasSinMovimientosEnElRango() throws Exception {
        mvc.perform(get("/api/reportes").param("fecha", "2022-02-11,2022-02-28").param("cliente", MARIANELA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentas", hasSize(2)))
                .andExpect(jsonPath("$.cuentas[0]['Saldo Disponible']").value(700.0))
                .andExpect(jsonPath("$.cuentas[1]['Saldo Disponible']").value(0.0))
                .andExpect(jsonPath("$.movimientos", hasSize(0)));
    }

    @Test
    @Order(7)
    void elSaldoDeCadaCuentaEsElDelCierreDelRango() throws Exception {
        mvc.perform(get("/api/reportes").param("fecha", "2022-02-01,2022-02-09").param("cliente", MARIANELA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentas", hasSize(2)))
                .andExpect(jsonPath("$.cuentas[0]['Saldo Disponible']").value(100.0))
                .andExpect(jsonPath("$.cuentas[1]['Saldo Disponible']").value(540.0))
                .andExpect(jsonPath("$.movimientos", hasSize(0)));
    }

    @Test
    @Order(8)
    void unaCuentaDesactivadaNoAdmiteMovimientos() throws Exception {
        mvc.perform(patch("/api/cuentas/{numero}", "495878").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value(false));

        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"495878\",\"valor\":10}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("La cuenta 495878 está inactiva y no admite movimientos"));
    }

    @Test
    @Order(9)
    void erroresDeEntradaRespondenConProblemDetail() throws Exception {
        mvc.perform(get("/api/reportes").param("fecha", "10/02/2022").param("cliente", MARIANELA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("fecha debe tener el formato yyyy-MM-dd,yyyy-MM-dd"));

        mvc.perform(post("/api/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"999999\",\"tipoCuenta\":\"AHORROS\",\"saldoInicial\":10,"
                                + "\"clienteId\":\"no-existe\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(startsWith("No existe el cliente no-existe")));

        mvc.perform(get("/api/cuentas/{numero}", "000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe la cuenta 000000"));

        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "corta")
                        .content("{\"numeroCuenta\":\"478758\",\"valor\":1.234}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Uno o más campos no son válidos"))
                .andExpect(jsonPath("$.errores.valor").value(startsWith("valor numérico fuera de límites")))
                .andExpect(jsonPath("$.errores['Idempotency-Key']")
                        .value("debe tener entre 8 y 64 caracteres [A-Za-z0-9-]"));

        mvc.perform(get("/api/movimientos").param("tamano", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.tamano").value("debe ser mayor que o igual a 1"));
    }

    @Test
    @Order(10)
    void cadaFilaDelReporteMuestraElSaldoAntesYDespuesDelMovimiento() throws Exception {
        movimiento("225487", "50", 750.0);
        movimiento("225487", "-25", 725.0);

        mvc.perform(get("/api/reportes").param("fecha", "2022-02-10").param("cliente", MARIANELA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentas[0]['Saldo Apertura']").value(100.0))
                .andExpect(jsonPath("$.cuentas[0]['Saldo Disponible']").value(725.0))
                .andExpect(jsonPath("$.movimientos", hasSize(4)))
                .andExpect(jsonPath("$.movimientos[0]['Saldo Inicial']").value(100.0))
                .andExpect(jsonPath("$.movimientos[0]['Saldo Disponible']").value(700.0))
                .andExpect(jsonPath("$.movimientos[1]['Saldo Inicial']").value(700.0))
                .andExpect(jsonPath("$.movimientos[1]['Saldo Disponible']").value(750.0))
                .andExpect(jsonPath("$.movimientos[2]['Saldo Inicial']").value(750.0))
                .andExpect(jsonPath("$.movimientos[2]['Saldo Disponible']").value(725.0));
    }
}
