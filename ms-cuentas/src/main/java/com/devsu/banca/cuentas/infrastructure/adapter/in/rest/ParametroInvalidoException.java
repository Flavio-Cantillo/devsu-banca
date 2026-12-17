package com.devsu.banca.cuentas.infrastructure.adapter.in.rest;

public class ParametroInvalidoException extends RuntimeException {

    public ParametroInvalidoException(String mensaje) {
        super(mensaje);
    }
}
