package com.devsu.banca.cuentas.domain.exception;

public class ClienteInactivoException extends ReglaNegocioException {

    public ClienteInactivoException(String clienteId) {
        super("El cliente " + clienteId + " está inactivo");
    }
}
