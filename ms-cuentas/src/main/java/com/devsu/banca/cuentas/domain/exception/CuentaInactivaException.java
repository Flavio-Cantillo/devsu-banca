package com.devsu.banca.cuentas.domain.exception;

public class CuentaInactivaException extends ReglaNegocioException {

    public CuentaInactivaException(String numeroCuenta) {
        super("La cuenta " + numeroCuenta + " está inactiva y no admite movimientos");
    }
}
