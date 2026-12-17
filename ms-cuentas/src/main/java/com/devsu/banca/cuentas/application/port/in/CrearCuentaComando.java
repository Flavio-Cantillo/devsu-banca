package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.domain.model.TipoCuenta;

import java.math.BigDecimal;

public record CrearCuentaComando(String numeroCuenta, TipoCuenta tipoCuenta, BigDecimal saldoInicial,
                                 Boolean estado, String clienteId) {
}
