package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.domain.model.Cuenta;

public record CuentaVista(Cuenta cuenta, String nombreCliente) {
}
