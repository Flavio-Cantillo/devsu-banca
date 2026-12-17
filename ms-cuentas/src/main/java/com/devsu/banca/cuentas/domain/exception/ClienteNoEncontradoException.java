package com.devsu.banca.cuentas.domain.exception;

public class ClienteNoEncontradoException extends RecursoNoEncontradoException {

    public ClienteNoEncontradoException(String clienteId) {
        super("No existe el cliente " + clienteId
                + " (si se acaba de crear, reintente en unos segundos)");
    }
}
