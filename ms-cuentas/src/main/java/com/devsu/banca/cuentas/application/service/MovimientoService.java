package com.devsu.banca.cuentas.application.service;

import com.devsu.banca.cuentas.application.Pagina;
import com.devsu.banca.cuentas.application.port.in.GestionarMovimientoUseCase;
import com.devsu.banca.cuentas.application.port.in.RegistrarMovimientoComando;
import com.devsu.banca.cuentas.application.port.in.ResultadoMovimiento;
import com.devsu.banca.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.CuentaRepositoryPort;
import com.devsu.banca.cuentas.application.port.out.MovimientoRepositoryPort;
import com.devsu.banca.cuentas.domain.exception.ClienteInactivoException;
import com.devsu.banca.cuentas.domain.exception.ConflictoException;
import com.devsu.banca.cuentas.domain.exception.CuentaNoEncontradaException;
import com.devsu.banca.cuentas.domain.exception.MovimientoNoEncontradoException;
import com.devsu.banca.cuentas.domain.exception.SaldoNoDisponibleException;
import com.devsu.banca.cuentas.domain.model.ClienteReferencia;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import com.devsu.banca.cuentas.domain.model.Dinero;
import com.devsu.banca.cuentas.domain.model.Movimiento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class MovimientoService implements GestionarMovimientoUseCase {

    private static final Logger log = LoggerFactory.getLogger(MovimientoService.class);

    private final CuentaRepositoryPort cuentas;
    private final MovimientoRepositoryPort movimientos;
    private final ClienteReferenciaRepositoryPort clientes;
    private final Clock clock;

    public MovimientoService(CuentaRepositoryPort cuentas, MovimientoRepositoryPort movimientos,
                             ClienteReferenciaRepositoryPort clientes, Clock clock) {
        this.cuentas = cuentas;
        this.movimientos = movimientos;
        this.clientes = clientes;
        this.clock = clock;
    }

    @Override
    public ResultadoMovimiento registrar(RegistrarMovimientoComando comando) {
        Cuenta cuenta = cuentas.buscarPorNumeroParaActualizar(comando.numeroCuenta())
                .orElseThrow(() -> new CuentaNoEncontradaException(comando.numeroCuenta()));

        Optional<ResultadoMovimiento> repetido = verificarIdempotencia(comando, cuenta);
        if (repetido.isPresent()) {
            return repetido.get();
        }

        ClienteReferencia titular = clientes.buscar(cuenta.getClienteId()).orElse(null);
        if (titular == null || !titular.estado()) {
            throw new ClienteInactivoException(cuenta.getClienteId());
        }

        Movimiento movimiento;
        try {
            movimiento = cuenta.registrarMovimiento(comando.valor(), LocalDateTime.now(clock),
                    comando.descripcion(), comando.idempotencyKey());
        } catch (SaldoNoDisponibleException e) {
            log.warn("Movimiento rechazado por saldo no disponible cuenta={} valor={}",
                    comando.numeroCuenta(), comando.valor());
            throw e;
        }
        cuentas.guardar(cuenta);
        Movimiento guardado = movimientos.guardar(movimiento);
        log.info("Movimiento registrado id={} cuenta={} tipo={} valor={} saldo={}", guardado.getId(),
                guardado.getNumeroCuenta(), guardado.getTipo(), guardado.getValor(), guardado.getSaldo());
        return new ResultadoMovimiento(guardado, false);
    }

    private Optional<ResultadoMovimiento> verificarIdempotencia(RegistrarMovimientoComando comando, Cuenta cuenta) {
        if (comando.idempotencyKey() == null) {
            return Optional.empty();
        }
        return movimientos.buscarPorIdempotencyKey(comando.idempotencyKey()).map(previo -> {
            if (!previo.correspondeA(cuenta.getId(), Dinero.normalizar(comando.valor(), "valor"))) {
                throw new ConflictoException("La Idempotency-Key ya se usó para una operación distinta");
            }
            log.info("Solicitud repetida con Idempotency-Key={}, se devuelve el movimiento {}",
                    comando.idempotencyKey(), previo.getId());
            return new ResultadoMovimiento(previo, true);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Movimiento obtener(Long id) {
        return movimientos.buscarPorId(id).orElseThrow(() -> new MovimientoNoEncontradoException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<Movimiento> listar(String numeroCuenta, int pagina, int tamano) {
        if (numeroCuenta != null && !cuentas.existeNumero(numeroCuenta)) {
            throw new CuentaNoEncontradaException(numeroCuenta);
        }
        return movimientos.listar(numeroCuenta, pagina, tamano);
    }

    @Override
    public Movimiento actualizarDescripcion(Long id, String descripcion) {
        Movimiento movimiento = obtener(id);
        movimiento.actualizarDescripcion(descripcion);
        return movimientos.guardar(movimiento);
    }
}
