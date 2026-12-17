package com.devsu.banca.cuentas.application.service;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SincronizarClienteService implements SincronizarClienteUseCase {

    private static final Logger log = LoggerFactory.getLogger(SincronizarClienteService.class);

    private final ClienteReferenciaRepositoryPort clientes;

    public SincronizarClienteService(ClienteReferenciaRepositoryPort clientes) {
        this.clientes = clientes;
    }

    @Override
    @Transactional
    public void aplicar(ClienteEvento evento) {
        if (evento.clienteId() == null || evento.clienteId().isBlank()) {
            log.warn("Evento {} sin clienteId: se ignora", evento.tipo());
            return;
        }
        boolean aplicado = clientes.guardarSiEsMasReciente(new ClienteReferencia(evento.clienteId(), evento.nombre(),
                evento.identificacion(), evento.clienteActivo()), evento.ocurridoEn());
        if (aplicado) {
            log.info("Cliente {} sincronizado (evento {})", evento.clienteId(), evento.tipo());
        } else {
            log.warn("Evento {} del cliente {} ocurrido en {} es anterior al último aplicado: se ignora",
                    evento.tipo(), evento.clienteId(), evento.ocurridoEn());
        }
    }
}
