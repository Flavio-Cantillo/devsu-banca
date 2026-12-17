package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.domain.model.Movimiento;

public record ResultadoMovimiento(Movimiento movimiento, boolean repetido) {
}
