package com.devsu.banca.clientes.application.event;

import com.devsu.banca.clientes.domain.model.Cliente;

import java.time.Clock;
import java.time.Instant;

public record ClienteEvento(
        TipoEventoCliente tipo,
        String clienteId,
        String nombre,
        String identificacion,
        boolean estado,
        Instant ocurridoEn) {

    public static ClienteEvento de(TipoEventoCliente tipo, Cliente cliente, Clock clock) {
        return new ClienteEvento(
                tipo,
                cliente.getClienteId(),
                cliente.getNombre(),
                cliente.getIdentificacion(),
                cliente.isEstado(),
                Instant.now(clock));
    }
}
