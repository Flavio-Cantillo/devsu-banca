package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteReferenciaJpaRepository extends JpaRepository<ClienteReferenciaEntity, String> {
}
