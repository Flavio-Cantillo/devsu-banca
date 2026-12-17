package com.devsu.banca.cuentas.integration;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.CrearCuentaComando;
import com.devsu.banca.cuentas.application.port.in.GestionarCuentaUseCase;
import com.devsu.banca.cuentas.application.port.in.GestionarMovimientoUseCase;
import com.devsu.banca.cuentas.application.port.in.RegistrarMovimientoComando;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.SaldoNoDisponibleException;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelojFijoConfig.class)
class ConcurrenciaYEventosIntegrationTest {

    private static final String CLIENTE = "c0ncurr3-0000-0000-0000-000000000001";
    private static final String CUENTA = "700001";

    @Autowired
    private SincronizarClienteUseCase sincronizar;
    @Autowired
    private ClienteReferenciaRepositoryPort replica;
    @Autowired
    private GestionarCuentaUseCase cuentas;
    @Autowired
    private GestionarMovimientoUseCase movimientos;

    private static ClienteEvento evento(String clienteId, String nombre, boolean estado, Instant ocurridoEn) {
        return new ClienteEvento("CLIENTE_ACTUALIZADO", clienteId, nombre, "1711111111", estado, ocurridoEn);
    }

    @Test
    void veinteRetirosSimultaneosNuncaDejanSaldoNegativoNiPierdenDebitos() throws Exception {
        sincronizar.aplicar(evento(CLIENTE, "Cliente Concurrente", true, Instant.now()));
        cuentas.crear(new CrearCuentaComando(CUENTA, TipoCuenta.AHORROS, new BigDecimal("1000"), true, CLIENTE));

        int hilos = 20;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            Callable<Boolean> retiro = () -> {
                largada.await();
                try {
                    movimientos.registrar(new RegistrarMovimientoComando(CUENTA, new BigDecimal("-100"), null, null));
                    return true;
                } catch (SaldoNoDisponibleException e) {
                    return false;
                }
            };
            resultados.add(pool.submit(retiro));
        }
        largada.countDown();

        int aprobados = 0;
        int rechazados = 0;
        for (Future<Boolean> resultado : resultados) {
            try {
                if (resultado.get()) {
                    aprobados++;
                } else {
                    rechazados++;
                }
            } catch (ExecutionException e) {
                throw new AssertionError("Error inesperado en un retiro concurrente", e.getCause());
            }
        }
        pool.shutdown();

        assertThat(aprobados).isEqualTo(10);
        assertThat(rechazados).isEqualTo(10);
        assertThat(cuentas.obtener(CUENTA).cuenta().getSaldoDisponible()).isEqualByComparingTo("0");
        assertThat(movimientos.listar(CUENTA, 0, 100).totalElementos()).isEqualTo(10);
    }

    @Test
    void unEventoAtrasadoNoSobrescribeUnoMasReciente() {
        String clienteId = "c0ncurr3-0000-0000-0000-000000000002";
        Instant t1 = Instant.parse("2022-02-10T15:00:00Z");
        Instant t2 = t1.plusSeconds(60);

        sincronizar.aplicar(evento(clienteId, "Nombre Nuevo", false, t2));
        sincronizar.aplicar(evento(clienteId, "Nombre Viejo", true, t1));

        ClienteReferencia copia = replica.buscar(clienteId).orElseThrow();
        assertThat(copia.nombre()).isEqualTo("Nombre Nuevo");
        assertThat(copia.estado()).isFalse();

        sincronizar.aplicar(evento(clienteId, "Nombre Final", true, t2.plusSeconds(1)));
        assertThat(replica.buscar(clienteId).orElseThrow().nombre()).isEqualTo("Nombre Final");
    }
}
