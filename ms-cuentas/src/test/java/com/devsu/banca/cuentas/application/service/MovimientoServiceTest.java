package com.devsu.banca.cuentas.application.service;

import com.devsu.banca.cuentas.application.port.in.RegistrarMovimientoComando;
import com.devsu.banca.cuentas.application.port.in.ResultadoMovimiento;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.CuentaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.MovimientoRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.CuentaInactivaException;
import com.devsu.banca.cuentas.domain.exception.CuentaNoEncontradaException;
import com.devsu.banca.cuentas.domain.exception.SaldoNoDisponibleException;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import com.devsu.banca.cuentas.domain.model.Movimiento;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;
import com.devsu.banca.cuentas.domain.model.TipoMovimiento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    private static final String NUMERO = "478758";
    private static final String CLIENTE = "cliente-1";
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2022-02-10T15:00:00Z"), ZONA);

    @Mock
    private CuentaRepositoryPort cuentas;
    @Mock
    private MovimientoRepositoryPort movimientos;
    @Mock
    private ClienteReferenciaRepositoryPort clientes;

    private MovimientoService servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new MovimientoService(cuentas, movimientos, clientes, RELOJ);
    }

    private void existeCuenta(String saldo, boolean activa) {
        Cuenta cuenta = Cuenta.reconstituir(1L, NUMERO, TipoCuenta.AHORROS, new BigDecimal(saldo), new BigDecimal(saldo),
                activa, CLIENTE);
        when(cuentas.buscarPorNumeroParaActualizar(NUMERO)).thenReturn(Optional.of(cuenta));
    }

    private void clienteActivo() {
        when(clientes.buscar(CLIENTE)).thenReturn(Optional.of(new ClienteReferencia(CLIENTE, "Jose Lema", "1712345678", true)));
    }

    private void guardarDevuelveLoRecibido() {
        when(movimientos.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private static RegistrarMovimientoComando comando(String valor, String idempotencyKey) {
        return new RegistrarMovimientoComando(NUMERO, new BigDecimal(valor), null, idempotencyKey);
    }

    @Test
    @DisplayName("F2: un depósito suma al saldo, guarda la cuenta bloqueada y el movimiento con la fecha del servidor")
    void depositoSumaAlSaldo() {
        existeCuenta("100", true);
        clienteActivo();
        guardarDevuelveLoRecibido();

        ResultadoMovimiento resultado = servicio.registrar(comando("600", null));

        assertThat(resultado.repetido()).isFalse();
        assertThat(resultado.movimiento().getTipo()).isEqualTo(TipoMovimiento.DEPOSITO);
        assertThat(resultado.movimiento().getSaldo()).isEqualByComparingTo("700");
        assertThat(resultado.movimiento().getFecha()).isEqualTo(LocalDateTime.now(RELOJ));
        ArgumentCaptor<Cuenta> guardada = ArgumentCaptor.forClass(Cuenta.class);
        verify(cuentas).guardar(guardada.capture());
        assertThat(guardada.getValue().getSaldoDisponible()).isEqualByComparingTo("700");
        verify(cuentas, never()).buscarPorNumero(any());
    }

    @Test
    @DisplayName("F2: un retiro con saldo suficiente resta del saldo")
    void retiroRestaDelSaldo() {
        existeCuenta("2000", true);
        clienteActivo();
        guardarDevuelveLoRecibido();

        ResultadoMovimiento resultado = servicio.registrar(comando("-575", null));

        assertThat(resultado.movimiento().getTipo()).isEqualTo(TipoMovimiento.RETIRO);
        assertThat(resultado.movimiento().getValor()).isEqualByComparingTo("-575");
        assertThat(resultado.movimiento().getSaldo()).isEqualByComparingTo("1425");
    }

    @Test
    @DisplayName("F3: un retiro sin saldo lanza 'Saldo no disponible' y no guarda nada")
    void retiroSinSaldoSeRechaza() {
        existeCuenta("150", true);
        clienteActivo();

        assertThatThrownBy(() -> servicio.registrar(comando("-1000", null)))
                .isInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");
        verify(cuentas, never()).guardar(any());
        verify(movimientos, never()).guardar(any());
    }

    @Test
    @DisplayName("Una cuenta inexistente responde 'No existe la cuenta' y no guarda nada")
    void cuentaInexistente() {
        when(cuentas.buscarPorNumeroParaActualizar(NUMERO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar(comando("100", null)))
                .isInstanceOf(CuentaNoEncontradaException.class)
                .hasMessage("No existe la cuenta " + NUMERO);
        verify(movimientos, never()).guardar(any());
    }

    @Test
    @DisplayName("Idempotencia: la misma Idempotency-Key devuelve el movimiento ya registrado sin volver a debitar")
    void idempotencyKeyRepetidaDevuelveElMovimientoPrevio() {
        existeCuenta("1425", true);
        Movimiento previo = Movimiento.reconstituir(7L, 1L, NUMERO, LocalDateTime.now(RELOJ), TipoMovimiento.RETIRO,
                new BigDecimal("-575.00"), new BigDecimal("1425.00"), "Retiro de 575.00", "retiro-0001");
        when(movimientos.buscarPorIdempotencyKey("retiro-0001")).thenReturn(Optional.of(previo));

        ResultadoMovimiento resultado = servicio.registrar(comando("-575", "retiro-0001"));

        assertThat(resultado.repetido()).isTrue();
        assertThat(resultado.movimiento()).isSameAs(previo);
        verify(cuentas, never()).guardar(any());
        verify(movimientos, never()).guardar(any());
    }

    @Test
    @DisplayName("Una cuenta inactiva no admite movimientos")
    void cuentaInactivaNoAdmiteMovimientos() {
        existeCuenta("500", false);
        clienteActivo();

        assertThatThrownBy(() -> servicio.registrar(comando("100", null)))
                .isInstanceOf(CuentaInactivaException.class)
                .hasMessage("La cuenta " + NUMERO + " está inactiva y no admite movimientos");
        verify(cuentas, never()).guardar(any());
        verify(movimientos, never()).guardar(any());
    }
}
