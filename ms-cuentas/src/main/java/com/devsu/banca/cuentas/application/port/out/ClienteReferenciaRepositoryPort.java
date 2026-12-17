package com.devsu.banca.cuentas.application.port.out;

import com.devsu.banca.cuentas.domain.model.ClienteReferencia;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface ClienteReferenciaRepositoryPort {

    Optional<ClienteReferencia> buscar(String clienteId);

    Map<String, ClienteReferencia> buscarTodos(Collection<String> clienteIds);

    boolean guardarSiEsMasReciente(ClienteReferencia cliente, Instant ocurridoEn);
}
