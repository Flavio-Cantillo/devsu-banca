package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ClienteReferenciaPersistenceAdapter implements ClienteReferenciaRepositoryPort {

    private final ClienteReferenciaJpaRepository jpa;
    private final Clock clock;

    public ClienteReferenciaPersistenceAdapter(ClienteReferenciaJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<ClienteReferencia> buscar(String clienteId) {
        return clienteId == null ? Optional.empty() : jpa.findById(clienteId).map(ClienteReferenciaPersistenceAdapter::aDominio);
    }

    @Override
    public Map<String, ClienteReferencia> buscarTodos(Collection<String> clienteIds) {
        if (clienteIds.isEmpty()) {
            return Map.of();
        }
        return jpa.findAllById(clienteIds).stream()
                .map(ClienteReferenciaPersistenceAdapter::aDominio)
                .collect(Collectors.toMap(ClienteReferencia::clienteId, Function.identity()));
    }

    @Override
    public boolean guardarSiEsMasReciente(ClienteReferencia cliente, Instant ocurridoEn) {
        ClienteReferenciaEntity entidad = jpa.findById(cliente.clienteId())
                .orElseGet(() -> new ClienteReferenciaEntity(cliente.clienteId()));
        if (ocurridoEn != null && entidad.getUltimoEventoEn() != null && ocurridoEn.isBefore(entidad.getUltimoEventoEn())) {
            return false;
        }
        entidad.setNombre(cliente.nombre());
        entidad.setIdentificacion(cliente.identificacion());
        entidad.setEstado(cliente.estado());
        entidad.setActualizadoEn(Instant.now(clock));
        if (ocurridoEn != null) {
            entidad.setUltimoEventoEn(ocurridoEn);
        }
        jpa.save(entidad);
        return true;
    }

    private static ClienteReferencia aDominio(ClienteReferenciaEntity e) {
        return new ClienteReferencia(e.getClienteId(), e.getNombre(), e.getIdentificacion(), e.isEstado());
    }
}
