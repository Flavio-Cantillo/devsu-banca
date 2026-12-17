package com.devsu.banca.cuentas.domain.exception;

public class CuentaNoEncontradaException extends RecursoNoEncontradoException {

    public CuentaNoEncontradaException(String numeroCuenta) {
        super("No existe la cuenta " + numeroCuenta);
    }
}
