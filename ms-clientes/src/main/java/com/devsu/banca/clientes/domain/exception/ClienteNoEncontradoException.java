package com.devsu.banca.clientes.domain.exception;

public class ClienteNoEncontradoException extends RecursoNoEncontradoException {

    public ClienteNoEncontradoException(String clienteId) {
        super("No existe un cliente con clienteId " + clienteId);
    }
}
