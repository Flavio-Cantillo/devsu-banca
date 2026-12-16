package com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.clientes.domain.model.Cliente;
import com.devsu.banca.clientes.domain.model.Genero;

public record ClienteResponse(
        String clienteId,
        String nombre,
        Genero genero,
        Integer edad,
        String identificacion,
        String direccion,
        String telefono,
        boolean estado) {

    public static ClienteResponse de(Cliente c) {
        return new ClienteResponse(c.getClienteId(), c.getNombre(), c.getGenero(), c.getEdad(),
                c.getIdentificacion(), c.getDireccion(), c.getTelefono(), c.isEstado());
    }
}
