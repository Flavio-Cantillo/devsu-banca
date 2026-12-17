package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.application.port.out.MovimientoRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.MovimientoNoEncontradoException;
import com.devsu.banca.cuentas.domain.model.Movimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class MovimientoPersistenceAdapter implements MovimientoRepositoryPort {

    private final MovimientoJpaRepository jpa;
    private final CuentaJpaRepository cuentas;

    public MovimientoPersistenceAdapter(MovimientoJpaRepository jpa, CuentaJpaRepository cuentas) {
        this.jpa = jpa;
        this.cuentas = cuentas;
    }

    @Override
    public Movimiento guardar(Movimiento movimiento) {
        MovimientoEntity entidad;
        if (movimiento.getId() == null) {
            entidad = new MovimientoEntity();
            entidad.setCuenta(cuentas.getReferenceById(movimiento.getCuentaId()));
            entidad.setFecha(movimiento.getFecha());
            entidad.setTipoMovimiento(movimiento.getTipo());
            entidad.setValor(movimiento.getValor());
            entidad.setSaldo(movimiento.getSaldo());
            entidad.setIdempotencyKey(movimiento.getIdempotencyKey());
        } else {
            entidad = jpa.findById(movimiento.getId())
                    .orElseThrow(() -> new MovimientoNoEncontradoException(movimiento.getId()));
        }
        entidad.setDescripcion(movimiento.getDescripcion());
        return aDominio(jpa.saveAndFlush(entidad));
    }

    @Override
    public Optional<Movimiento> buscarPorId(Long id) {
        return jpa.buscarConCuenta(id).map(MovimientoPersistenceAdapter::aDominio);
    }

    @Override
    public Optional<Movimiento> buscarPorIdempotencyKey(String idempotencyKey) {
        return jpa.buscarPorIdempotencyKey(idempotencyKey).map(MovimientoPersistenceAdapter::aDominio);
    }

    @Override
    public Pagina<Movimiento> listar(String numeroCuenta, int pagina, int tamano) {
        Pageable pageable = PageRequest.of(pagina, tamano, Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
        Page<MovimientoEntity> resultado = numeroCuenta == null || numeroCuenta.isBlank()
                ? jpa.listarTodos(pageable)
                : jpa.listarPorCuenta(numeroCuenta, pageable);
        return new Pagina<>(resultado.getContent().stream().map(MovimientoPersistenceAdapter::aDominio).toList(),
                resultado.getNumber(), resultado.getSize(), resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public List<Movimiento> buscarEnRango(Collection<Long> cuentaIds, LocalDateTime desde, LocalDateTime hastaExclusivo) {
        return jpa.buscarEnRango(cuentaIds, desde, hastaExclusivo).stream()
                .map(MovimientoPersistenceAdapter::aDominio).toList();
    }

    @Override
    public List<Movimiento> ultimosAntesDe(Collection<Long> cuentaIds, LocalDateTime hastaExclusivo) {
        return jpa.ultimosAntesDe(cuentaIds, hastaExclusivo).stream()
                .map(MovimientoPersistenceAdapter::aDominio).toList();
    }

    static Movimiento aDominio(MovimientoEntity e) {
        return Movimiento.reconstituir(e.getId(), e.getCuenta().getId(), e.getCuenta().getNumeroCuenta(),
                e.getFecha(), e.getTipoMovimiento(), e.getValor(), e.getSaldo(), e.getDescripcion(),
                e.getIdempotencyKey());
    }
}
