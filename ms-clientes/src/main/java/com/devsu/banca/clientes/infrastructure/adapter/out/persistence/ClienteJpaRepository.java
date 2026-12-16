package com.devsu.banca.clientes.infrastructure.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClienteJpaRepository extends JpaRepository<ClienteEntity, Long> {

    Optional<ClienteEntity> findByClienteIdAndEliminadoFalse(String clienteId);

    boolean existsByIdentificacion(String identificacion);

    Page<ClienteEntity> findByEliminadoFalse(Pageable pageable);
}
