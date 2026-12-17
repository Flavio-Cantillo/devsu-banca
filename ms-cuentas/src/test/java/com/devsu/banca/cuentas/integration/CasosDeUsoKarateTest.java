package com.devsu.banca.cuentas.integration;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(RelojFijoConfig.class)
class CasosDeUsoKarateTest {

    private static final String JOSE = "c1a2b3c4-0000-0000-0000-00000000a001";
    private static final String MARIANELA = "c1a2b3c4-0000-0000-0000-00000000a002";
    private static final String JUAN = "c1a2b3c4-0000-0000-0000-00000000a003";

    @LocalServerPort
    private int puerto;

    @Autowired
    private SincronizarClienteUseCase sincronizar;

    @Test
    void casosDeUsoDelEnunciado() {
        sincronizar.aplicar(evento(JOSE, "Jose Lema", "1712345678"));
        sincronizar.aplicar(evento(MARIANELA, "Marianela Montalvo", "1709876543"));
        sincronizar.aplicar(evento(JUAN, "Juan Osorio", "1700000001"));

        Results resultados = Runner.path("classpath:karate/casos-de-uso.feature")
                .systemProperty("karate.port", String.valueOf(puerto))
                .systemProperty("cliente.jose", JOSE)
                .systemProperty("cliente.marianela", MARIANELA)
                .systemProperty("cliente.juan", JUAN)
                .parallel(1);

        assertThat(resultados.getScenariosTotal()).isPositive();
        assertThat(resultados.getFailCount()).as(resultados.getErrorMessages()).isZero();
    }

    private static ClienteEvento evento(String clienteId, String nombre, String identificacion) {
        return new ClienteEvento("CLIENTE_CREADO", clienteId, nombre, identificacion, true, Instant.now());
    }
}
