package com.devsu.banca.cuentas.application.service;

import com.devsu.banca.cuentas.application.port.in.EstadoCuenta;
import com.devsu.banca.cuentas.application.port.in.GenerarEstadoCuentaUseCase;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.CuentaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.MovimientoRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.ClienteNoEncontradoException;
import com.devsu.banca.cuentas.domain.exception.ReglaNegocioException;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import com.devsu.banca.cuentas.domain.model.Movimiento;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class EstadoCuentaService implements GenerarEstadoCuentaUseCase {

    private final ClienteReferenciaRepositoryPort clientes;
    private final CuentaRepositoryPort cuentas;
    private final MovimientoRepositoryPort movimientos;
    private final int diasMaximos;

    public EstadoCuentaService(ClienteReferenciaRepositoryPort clientes, CuentaRepositoryPort cuentas,
                               MovimientoRepositoryPort movimientos,
                               @Value("${app.reportes.dias-maximos:366}") int diasMaximos) {
        this.clientes = clientes;
        this.cuentas = cuentas;
        this.movimientos = movimientos;
        this.diasMaximos = diasMaximos;
    }

    @Override
    public EstadoCuenta generar(String clienteId, LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        ClienteReferencia cliente = clientes.buscar(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime finExclusivo = hasta.plusDays(1).atStartOfDay();
        List<Cuenta> cuentasCliente = cuentas.listarPorCliente(clienteId);

        List<Long> ids = cuentasCliente.stream().map(Cuenta::getId).toList();
        Map<Long, List<Movimiento>> porCuenta = ids.isEmpty()
                ? Map.of()
                : movimientos.buscarEnRango(ids, inicio, finExclusivo).stream()
                        .collect(Collectors.groupingBy(Movimiento::getCuentaId));
        Map<Long, BigDecimal> saldoAlCierre = ids.isEmpty()
                ? Map.of()
                : movimientos.ultimosAntesDe(ids, finExclusivo).stream()
                        .collect(Collectors.toMap(Movimiento::getCuentaId, Movimiento::getSaldo));

        List<EstadoCuenta.CuentaConMovimientos> detalle = cuentasCliente.stream()
                .map(c -> new EstadoCuenta.CuentaConMovimientos(c.getNumeroCuenta(), c.getTipoCuenta(),
                        c.getSaldoInicial(), saldoAlCierre.getOrDefault(c.getId(), c.getSaldoInicial()), c.isEstado(),
                        porCuenta.getOrDefault(c.getId(), List.of())))
                .toList();
        return new EstadoCuenta(cliente.nombre(), desde, hasta, detalle);
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new ReglaNegocioException("La fecha inicial debe ser menor o igual a la final");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > diasMaximos) {
            throw new ReglaNegocioException("El rango del reporte no puede superar " + diasMaximos + " días");
        }
    }
}
