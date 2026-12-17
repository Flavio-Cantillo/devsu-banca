package com.devsu.banca.cuentas.infrastructure.adapter.in.messaging;

public class MensajeInvalidoException extends RuntimeException {

    public MensajeInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
