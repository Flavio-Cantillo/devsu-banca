package com.devsu.banca.clientes.domain.model;

public record DatosPersona(
        String nombre,
        Genero genero,
        Integer edad,
        String identificacion,
        String direccion,
        String telefono) {
}
