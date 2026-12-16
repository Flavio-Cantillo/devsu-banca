package com.devsu.banca.clientes.application.port.in;

import com.devsu.banca.clientes.domain.model.Genero;

public record ParcialClienteComando(
        String nombre,
        Genero genero,
        Integer edad,
        String direccion,
        String telefono,
        String contrasena,
        Boolean estado) {
}
