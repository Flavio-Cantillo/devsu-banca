package com.devsu.banca.cuentas.application.port.in;

import com.devsu.banca.cuentas.application.event.ClienteEvento;

public interface SincronizarClienteUseCase {

    void aplicar(ClienteEvento evento);
}
