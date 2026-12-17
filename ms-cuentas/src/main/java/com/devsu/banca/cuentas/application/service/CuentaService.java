package com.devsu.banca.cuentas.application.service;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.application.port.in.CrearCuentaComando;
import com.devsu.banca.cuentas.application.port.in.CuentaVista;
import com.devsu.banca.cuentas.application.port.in.GestionarCuentaUseCase;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.CuentaRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.ClienteInactivoException;
import com.devsu.banca.cuentas.domain.exception.ClienteNoEncontradoException;
import com.devsu.banca.cuentas.domain.exception.CuentaNoEncontradaException;
import com.devsu.banca.cuentas.domain.exception.NumeroCuentaDuplicadoException;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class CuentaService implements GestionarCuentaUseCase {

    private static final Logger log = LoggerFactory.getLogger(CuentaService.class);

    private final CuentaRepositoryPort cuentas;
    private final ClienteReferenciaRepositoryPort clientes;

    public CuentaService(CuentaRepositoryPort cuentas, ClienteReferenciaRepositoryPort clientes) {
        this.cuentas = cuentas;
        this.clientes = clientes;
    }

    @Override
    public CuentaVista crear(CrearCuentaComando comando) {
        ClienteReferencia titular = clientes.buscar(comando.clienteId())
                .orElseThrow(() -> new ClienteNoEncontradoException(comando.clienteId()));
        if (!titular.estado()) {
            throw new ClienteInactivoException(comando.clienteId());
        }
        if (cuentas.existeNumero(comando.numeroCuenta())) {
            throw new NumeroCuentaDuplicadoException(comando.numeroCuenta());
        }
        Cuenta cuenta = Cuenta.abrir(comando.numeroCuenta(), comando.tipoCuenta(), comando.saldoInicial(),
                !Boolean.FALSE.equals(comando.estado()), comando.clienteId());
        Cuenta guardada = cuentas.guardar(cuenta);
        log.info("Cuenta abierta numero={} clienteId={}", guardada.getNumeroCuenta(), guardada.getClienteId());
        return new CuentaVista(guardada, titular.nombre());
    }

    @Override
    @Transactional(readOnly = true)
    public CuentaVista obtener(String numeroCuenta) {
        return conTitular(buscar(numeroCuenta));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<CuentaVista> listar(String clienteId, int pagina, int tamano) {
        Pagina<Cuenta> resultado = cuentas.listar(clienteId, pagina, tamano);
        Set<String> ids = resultado.contenido().stream().map(Cuenta::getClienteId).collect(Collectors.toSet());
        Map<String, ClienteReferencia> titulares = clientes.buscarTodos(ids);
        return resultado.map(c -> new CuentaVista(c, Optional.ofNullable(titulares.get(c.getClienteId()))
                .map(ClienteReferencia::nombre).orElse(null)));
    }

    @Override
    public CuentaVista actualizar(String numeroCuenta, TipoCuenta tipoCuenta, boolean estado) {
        Cuenta cuenta = buscar(numeroCuenta);
        cuenta.actualizar(tipoCuenta, estado);
        return conTitular(cuentas.guardar(cuenta));
    }

    @Override
    public CuentaVista actualizarParcialmente(String numeroCuenta, TipoCuenta tipoCuenta, Boolean estado) {
        Cuenta cuenta = buscar(numeroCuenta);
        cuenta.actualizar(tipoCuenta != null ? tipoCuenta : cuenta.getTipoCuenta(),
                estado != null ? estado : cuenta.isEstado());
        return conTitular(cuentas.guardar(cuenta));
    }

    private Cuenta buscar(String numeroCuenta) {
        return cuentas.buscarPorNumero(numeroCuenta).orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
    }

    private CuentaVista conTitular(Cuenta cuenta) {
        String nombre = clientes.buscar(cuenta.getClienteId()).map(ClienteReferencia::nombre).orElse(null);
        return new CuentaVista(cuenta, nombre);
    }
}
