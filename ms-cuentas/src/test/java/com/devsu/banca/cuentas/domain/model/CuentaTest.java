package com.devsu.banca.cuentas.domain.model;

import com.devsu.banca.cuentas.domain.exception.CuentaInactivaException;
import com.devsu.banca.cuentas.domain.exception.ReglaNegocioException;
import com.devsu.banca.cuentas.domain.exception.SaldoNoDisponibleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CuentaTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2022, 2, 10, 10, 0);

    private static Cuenta cuentaCon(String saldo) {
        return Cuenta.reconstituir(1L, "478758", TipoCuenta.AHORROS, new BigDecimal(saldo), new BigDecimal(saldo),
                true, "cliente-1");
    }

    private static BigDecimal dinero(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    @DisplayName("F2: un retiro con saldo suficiente actualiza el saldo y registra el movimiento")
    void retiroActualizaElSaldo() {
        Cuenta cuenta = cuentaCon("2000");

        Movimiento movimiento = cuenta.registrarMovimiento(dinero("-575"), FECHA, null, null);

        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("1425");
        assertThat(movimiento.getTipo()).isEqualTo(TipoMovimiento.RETIRO);
        assertThat(movimiento.getValor()).isEqualByComparingTo("-575");
        assertThat(movimiento.getSaldo()).isEqualByComparingTo("1425");
        assertThat(movimiento.saldoAnterior()).isEqualByComparingTo("2000");
    }

    @Test
    @DisplayName("F2: un depósito suma al saldo")
    void depositoSumaAlSaldo() {
        Cuenta cuenta = cuentaCon("100");

        Movimiento movimiento = cuenta.registrarMovimiento(dinero("600"), FECHA, null, null);

        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("700");
        assertThat(movimiento.getTipo()).isEqualTo(TipoMovimiento.DEPOSITO);
    }

    @Test
    @DisplayName("F3: un retiro mayor al saldo lanza 'Saldo no disponible' y no modifica el saldo")
    void retiroSinSaldoSeRechaza() {
        Cuenta cuenta = cuentaCon("150");

        assertThatThrownBy(() -> cuenta.registrarMovimiento(dinero("-1000"), FECHA, null, null))
                .isInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");
        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("150");
    }

    @Test
    @DisplayName("F3: retirar exactamente todo el saldo está permitido y deja la cuenta en cero")
    void retiroDeTodoElSaldoDejaCero() {
        Cuenta cuenta = cuentaCon("540");

        cuenta.registrarMovimiento(dinero("-540"), FECHA, null, null);

        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Una cuenta inactiva no admite movimientos")
    void cuentaInactivaNoAdmiteMovimientos() {
        Cuenta cuenta = cuentaCon("100");
        cuenta.actualizar(TipoCuenta.AHORROS, false);

        assertThatThrownBy(() -> cuenta.registrarMovimiento(dinero("10"), FECHA, null, null))
                .isInstanceOf(CuentaInactivaException.class);
        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("Un movimiento de valor cero o con más de 2 decimales se rechaza")
    void valoresInvalidosSeRechazan() {
        Cuenta cuenta = cuentaCon("100");

        assertThatThrownBy(() -> cuenta.registrarMovimiento(dinero("0"), FECHA, null, null))
                .isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> cuenta.registrarMovimiento(dinero("1.234"), FECHA, null, null))
                .isInstanceOf(ReglaNegocioException.class);
        assertThat(cuenta.getSaldoDisponible()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("No se puede abrir una cuenta con saldo inicial negativo")
    void saldoInicialNegativoSeRechaza() {
        assertThatThrownBy(() -> Cuenta.abrir("478758", TipoCuenta.AHORROS, dinero("-1"), true, "cliente-1"))
                .isInstanceOf(ReglaNegocioException.class);
    }
}
