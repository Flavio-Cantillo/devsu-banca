package com.devsu.banca.cuentas.application.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClienteEvento(
        String tipo,
        String clienteId,
        String nombre,
        String identificacion,
        boolean estado,
        Instant ocurridoEn) {

    public static final String CLIENTE_ELIMINADO = "CLIENTE_ELIMINADO";

    public boolean clienteActivo() {
        return estado && !CLIENTE_ELIMINADO.equals(tipo);
    }
}
