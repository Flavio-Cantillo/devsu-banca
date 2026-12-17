package com.devsu.banca.cuentas.application.port.in;

import java.math.BigDecimal;

public record RegistrarMovimientoComando(String numeroCuenta, BigDecimal valor, String descripcion,
                                         String idempotencyKey) {
}
