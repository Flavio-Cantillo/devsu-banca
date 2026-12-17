package com.devsu.banca.cuentas.application.port.out;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.domain.model.Cuenta;

import java.util.List;
import java.util.Optional;

public interface CuentaRepositoryPort {

    Cuenta guardar(Cuenta cuenta);

    Optional<Cuenta> buscarPorNumero(String numeroCuenta);

    Optional<Cuenta> buscarPorNumeroParaActualizar(String numeroCuenta);

    boolean existeNumero(String numeroCuenta);

    Pagina<Cuenta> listar(String clienteId, int pagina, int tamano);

    List<Cuenta> listarPorCliente(String clienteId);
}
