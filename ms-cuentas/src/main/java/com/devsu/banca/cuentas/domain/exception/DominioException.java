package com.devsu.banca.cuentas.domain.exception;

public abstract class DominioException extends RuntimeException {

    protected DominioException(String mensaje) {
        super(mensaje);
    }
}
