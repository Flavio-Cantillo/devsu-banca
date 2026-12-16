package com.devsu.banca.clientes.domain.exception;

public class IdentificacionDuplicadaException extends ConflictoException {

    public IdentificacionDuplicadaException(String identificacion) {
        super("Ya existe una persona registrada con la identificación " + identificacion);
    }
}
