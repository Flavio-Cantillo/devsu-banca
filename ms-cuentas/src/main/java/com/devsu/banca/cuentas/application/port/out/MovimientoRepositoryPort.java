package com.devsu.banca.cuentas.application.port.out;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.domain.model.Movimiento;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MovimientoRepositoryPort {

    Movimiento guardar(Movimiento movimiento);

    Optional<Movimiento> buscarPorId(Long id);

    Optional<Movimiento> buscarPorIdempotencyKey(String idempotencyKey);

    Pagina<Movimiento> listar(String numeroCuenta, int pagina, int tamano);

    List<Movimiento> buscarEnRango(Collection<Long> cuentaIds, LocalDateTime desde, LocalDateTime hastaExclusivo);

    List<Movimiento> ultimosAntesDe(Collection<Long> cuentaIds, LocalDateTime hastaExclusivo);
}
