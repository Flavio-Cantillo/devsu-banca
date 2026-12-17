package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MovimientoJpaRepository extends JpaRepository<MovimientoEntity, Long> {

    @Query("select m from MovimientoEntity m join fetch m.cuenta where m.id = :id")
    Optional<MovimientoEntity> buscarConCuenta(@Param("id") Long id);

    @Query("select m from MovimientoEntity m join fetch m.cuenta where m.idempotencyKey = :clave")
    Optional<MovimientoEntity> buscarPorIdempotencyKey(@Param("clave") String clave);

    @Query(value = "select m from MovimientoEntity m join fetch m.cuenta",
            countQuery = "select count(m) from MovimientoEntity m")
    Page<MovimientoEntity> listarTodos(Pageable pageable);

    @Query(value = "select m from MovimientoEntity m join fetch m.cuenta c where c.numeroCuenta = :numero",
            countQuery = "select count(m) from MovimientoEntity m where m.cuenta.numeroCuenta = :numero")
    Page<MovimientoEntity> listarPorCuenta(@Param("numero") String numeroCuenta, Pageable pageable);

    @Query("""
            select m from MovimientoEntity m join fetch m.cuenta c
            where c.id in :cuentaIds and m.fecha >= :desde and m.fecha < :hasta
            order by c.numeroCuenta, m.fecha, m.id
            """)
    List<MovimientoEntity> buscarEnRango(@Param("cuentaIds") Collection<Long> cuentaIds,
                                         @Param("desde") LocalDateTime desde,
                                         @Param("hasta") LocalDateTime hasta);

    @Query("""
            select m from MovimientoEntity m join fetch m.cuenta c
            where c.id in :cuentaIds
              and m.id = (select m2.id from MovimientoEntity m2
                          where m2.cuenta = c and m2.fecha < :hasta
                          order by m2.fecha desc, m2.id desc
                          limit 1)
            """)
    List<MovimientoEntity> ultimosAntesDe(@Param("cuentaIds") Collection<Long> cuentaIds,
                                          @Param("hasta") LocalDateTime hasta);
}
