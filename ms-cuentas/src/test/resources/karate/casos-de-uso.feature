@parallel=false
Feature: Casos de uso 2 a 5 del enunciado contra la API de ms-cuentas

  La ejecuta CasosDeUsoKarateTest con "mvn verify": levanta ms-cuentas en un puerto aleatorio con H2,
  fija la fecha del sistema en el 10/2/2022 y carga los clientes del caso 1 en la réplica local
  (en el despliegue llegan desde ms-clientes por Kafka). Los escenarios se ejecutan en orden:
  cada uno parte del estado que deja el anterior, como en la colección de Postman.

  Background:
    * url 'http://localhost:' + karate.properties['karate.port'] + '/api'
    * def jose = karate.properties['cliente.jose']
    * def marianela = karate.properties['cliente.marianela']
    * def juan = karate.properties['cliente.juan']
    * def clientes = { jose: '#(jose)', marianela: '#(marianela)', juan: '#(juan)' }

  Scenario Outline: Casos 2 y 3 - crear la cuenta <numero> (<tipo>) de <nombre>
    Given path 'cuentas'
    And request { numeroCuenta: '<numero>', tipoCuenta: '<tipo>', saldoInicial: <saldo>, estado: true, clienteId: '#(clientes.<cliente>)' }
    When method post
    Then status 201
    And match responseHeaders['Location'][0] == '#regex .*/api/cuentas/<numero>'
    And match response == { numeroCuenta: '<numero>', tipoCuenta: '<tipo>', saldoInicial: <saldo>, saldoDisponible: <saldo>, estado: true, clienteId: '#(clientes.<cliente>)', cliente: '<nombre>' }

    Examples:
      | numero | tipo      | saldo | cliente   | nombre             |
      | 478758 | AHORROS   | 2000  | jose      | Jose Lema          |
      | 225487 | CORRIENTE | 100   | marianela | Marianela Montalvo |
      | 495878 | AHORROS   | 0     | juan      | Juan Osorio        |
      | 496825 | AHORROS   | 540   | marianela | Marianela Montalvo |
      | 585545 | CORRIENTE | 1000  | jose      | Jose Lema          |

  Scenario: Caso 3 - Jose Lema queda con dos cuentas
    Given path 'cuentas'
    And param clienteId = clientes.jose
    When method get
    Then status 200
    And match response.contenido[*].numeroCuenta contains only ['478758', '585545']

  Scenario Outline: Caso 4 - <tipoMovimiento> de <valor> en <numero> deja el saldo en <saldo>
    Given path 'movimientos'
    And request { numeroCuenta: '<numero>', valor: <valor> }
    When method post
    Then status 201
    And match response contains { numeroCuenta: '<numero>', tipoMovimiento: '<tipoMovimiento>', valor: <valor>, saldo: <saldo> }

    Given path 'cuentas', '<numero>'
    When method get
    Then status 200
    And match response.saldoDisponible == <saldo>

    Examples:
      | numero | valor | saldo | tipoMovimiento |
      | 478758 | -575  | 1425  | RETIRO         |
      | 225487 | 600   | 700   | DEPOSITO       |
      | 495878 | 150   | 150   | DEPOSITO       |
      | 496825 | -540  | 0     | RETIRO         |

  Scenario: F3 - un retiro sin saldo responde "Saldo no disponible" y no modifica la cuenta
    Given path 'movimientos'
    And request { numeroCuenta: '495878', valor: -1000 }
    When method post
    Then status 422
    And match response contains { status: 422, title: 'Unprocessable Entity', detail: 'Saldo no disponible' }

    Given path 'cuentas', '495878'
    When method get
    Then match response.saldoDisponible == 150

  Scenario: Idempotencia - un reintento con la misma Idempotency-Key no debita dos veces
    * def retiro = { numeroCuenta: '585545', valor: -100 }

    Given path 'movimientos'
    And header Idempotency-Key = 'karate-585545-0001'
    And request retiro
    When method post
    Then status 201
    And match response.saldo == 900
    * def primero = response

    Given path 'movimientos'
    And header Idempotency-Key = 'karate-585545-0001'
    And request retiro
    When method post
    Then status 200
    And match responseHeaders['Idempotent-Replayed'][0] == 'true'
    And match response == primero

    Given path 'cuentas', '585545'
    When method get
    Then match response.saldoDisponible == 900

  Scenario: Caso 5 - estado de cuenta de Marianela Montalvo: cuentas con su saldo y movimientos con el formato del Ejemplo Json
    Given path 'reportes'
    And param fecha = '2022-02-01,2022-02-28'
    And param cliente = clientes.marianela
    When method get
    Then status 200
    And match response ==
      """
      {
        "cliente": "Marianela Montalvo",
        "desde": "2022-02-01",
        "hasta": "2022-02-28",
        "cuentas": [
          { "Numero Cuenta": "225487", "Tipo": "Corriente", "Saldo Apertura": 100, "Estado": true, "Saldo Disponible": 700 },
          { "Numero Cuenta": "496825", "Tipo": "Ahorros", "Saldo Apertura": 540, "Estado": true, "Saldo Disponible": 0 }
        ],
        "movimientos": [
          { "Fecha": "10/2/2022", "Cliente": "Marianela Montalvo", "Numero Cuenta": "225487", "Tipo": "Corriente",
            "Saldo Inicial": 100, "Estado": true, "Movimiento": 600, "Saldo Disponible": 700 },
          { "Fecha": "10/2/2022", "Cliente": "Marianela Montalvo", "Numero Cuenta": "496825", "Tipo": "Ahorros",
            "Saldo Inicial": 540, "Estado": true, "Movimiento": -540, "Saldo Disponible": 0 }
        ]
      }
      """

  Scenario: Caso 5 - en un periodo anterior a los movimientos cada cuenta muestra el saldo que tenía entonces
    Given path 'reportes'
    And param fecha = '2022-02-01,2022-02-09'
    And param cliente = clientes.marianela
    When method get
    Then status 200
    And match response.cuentas[*]['Saldo Disponible'] == [100, 540]
    And match response.movimientos == []
