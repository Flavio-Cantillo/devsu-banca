package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.application.port.out.CuentaRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.CuentaNoEncontradaException;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CuentaPersistenceAdapter implements CuentaRepositoryPort {

    private final CuentaJpaRepository jpa;

    public CuentaPersistenceAdapter(CuentaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Cuenta guardar(Cuenta cuenta) {
        CuentaEntity entidad;
        if (cuenta.getId() == null) {
            entidad = new CuentaEntity();
            entidad.setNumeroCuenta(cuenta.getNumeroCuenta());
            entidad.setSaldoInicial(cuenta.getSaldoInicial());
            entidad.setClienteId(cuenta.getClienteId());
        } else {
            entidad = jpa.findById(cuenta.getId())
                    .orElseThrow(() -> new CuentaNoEncontradaException(cuenta.getNumeroCuenta()));
        }
        entidad.setTipoCuenta(cuenta.getTipoCuenta());
        entidad.setSaldoDisponible(cuenta.getSaldoDisponible());
        entidad.setEstado(cuenta.isEstado());
        return aDominio(jpa.saveAndFlush(entidad));
    }

    @Override
    public Optional<Cuenta> buscarPorNumero(String numeroCuenta) {
        return jpa.findByNumeroCuenta(numeroCuenta).map(CuentaPersistenceAdapter::aDominio);
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroParaActualizar(String numeroCuenta) {
        return jpa.findByNumeroCuentaParaActualizar(numeroCuenta).map(CuentaPersistenceAdapter::aDominio);
    }

    @Override
    public boolean existeNumero(String numeroCuenta) {
        return jpa.existsByNumeroCuenta(numeroCuenta);
    }

    @Override
    public Pagina<Cuenta> listar(String clienteId, int pagina, int tamano) {
        Pageable pageable = PageRequest.of(pagina, tamano, Sort.by("numeroCuenta"));
        Page<CuentaEntity> resultado = clienteId == null || clienteId.isBlank()
                ? jpa.findAll(pageable)
                : jpa.findByClienteId(clienteId, pageable);
        return new Pagina<>(resultado.getContent().stream().map(CuentaPersistenceAdapter::aDominio).toList(),
                resultado.getNumber(), resultado.getSize(), resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public List<Cuenta> listarPorCliente(String clienteId) {
        return jpa.findByClienteIdOrderByNumeroCuenta(clienteId).stream().map(CuentaPersistenceAdapter::aDominio).toList();
    }

    static Cuenta aDominio(CuentaEntity e) {
        return Cuenta.reconstituir(e.getId(), e.getNumeroCuenta(), e.getTipoCuenta(), e.getSaldoInicial(),
                e.getSaldoDisponible(), e.isEstado(), e.getClienteId());
    }
}
