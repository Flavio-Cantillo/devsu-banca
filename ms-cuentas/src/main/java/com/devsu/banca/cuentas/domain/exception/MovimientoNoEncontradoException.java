package com.devsu.banca.cuentas.domain.exception;

public class MovimientoNoEncontradoException extends RecursoNoEncontradoException {

    public MovimientoNoEncontradoException(Long id) {
        super("No existe el movimiento " + id);
    }
}
