package com.devsu.banca.cuentas.domain.exception;

public class NumeroCuentaDuplicadoException extends ConflictoException {

    public NumeroCuentaDuplicadoException(String numeroCuenta) {
        super("Ya existe la cuenta " + numeroCuenta);
    }
}
