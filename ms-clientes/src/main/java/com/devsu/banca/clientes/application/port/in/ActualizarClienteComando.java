package com.devsu.banca.clientes.application.port.in;

import com.devsu.banca.clientes.domain.model.DatosPersona;

public record ActualizarClienteComando(DatosPersona datos, String contrasena, boolean estado) {
}
