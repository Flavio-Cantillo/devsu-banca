package com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.clientes.domain.model.Genero;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientePatchRequest(
        @Size(min = 3, max = 100) String nombre,
        Genero genero,
        @Min(18) @Max(120) Integer edad,
        @Size(max = 200) String direccion,
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "debe tener entre 7 y 15 dígitos") String telefono,
        @Size(min = 4, max = 72) String contrasena,
        Boolean estado) {
}
