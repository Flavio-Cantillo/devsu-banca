package com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.clientes.domain.model.Genero;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteCreateRequest(
        @NotBlank @Size(min = 3, max = 100) String nombre,
        @NotNull Genero genero,
        @NotNull @Min(18) @Max(120) Integer edad,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{5,20}$", message = "debe tener entre 5 y 20 caracteres alfanuméricos")
        String identificacion,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "debe tener entre 7 y 15 dígitos") String telefono,
        @NotBlank @Size(min = 4, max = 72) String contrasena,
        Boolean estado) {
}
