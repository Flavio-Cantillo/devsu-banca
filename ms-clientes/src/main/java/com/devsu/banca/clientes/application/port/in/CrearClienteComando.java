package com.devsu.banca.clientes.application.port.in;

import com.devsu.banca.clientes.domain.model.DatosPersona;

public record CrearClienteComando(DatosPersona datos, String contrasena, Boolean estado) {
}
