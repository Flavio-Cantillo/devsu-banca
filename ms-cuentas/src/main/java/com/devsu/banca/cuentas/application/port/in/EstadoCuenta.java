package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.domain.model.Movimiento;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstadoCuenta(String nombreCliente, LocalDate desde, LocalDate hasta,
                           List<CuentaConMovimientos> cuentas) {

    public record CuentaConMovimientos(
            String numeroCuenta,
            TipoCuenta tipoCuenta,
            BigDecimal saldoApertura,
            BigDecimal saldoAlCierre,
            boolean estado,
            List<Movimiento> movimientos) {
    }
}
