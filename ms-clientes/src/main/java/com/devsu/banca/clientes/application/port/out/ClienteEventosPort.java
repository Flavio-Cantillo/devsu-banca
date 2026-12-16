package com.devsu.banca.clientes.application.port.out;

import com.devsu.banca.clientes.application.event.ClienteEvento;

public interface ClienteEventosPort {

    void publicar(ClienteEvento evento);
}
