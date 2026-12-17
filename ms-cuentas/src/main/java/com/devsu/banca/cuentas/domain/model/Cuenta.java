package com.devsu.banca.cuentas.domain.model;

import com.devsu.banca.cuentas.domain.exception.CuentaInactivaException;
import com.devsu.banca.cuentas.domain.exception.ReglaNegocioException;
import com.devsu.banca.cuentas.domain.exception.SaldoNoDisponibleException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class Cuenta {

    private static final Pattern NUMERO = Pattern.compile("^[0-9]{6,20}$");

    private final Long id;
    private final String numeroCuenta;
    private TipoCuenta tipoCuenta;
    private final BigDecimal saldoInicial;
    private BigDecimal saldoDisponible;
    private boolean estado;
    private final String clienteId;

    private Cuenta(Long id, String numeroCuenta, TipoCuenta tipoCuenta, BigDecimal saldoInicial,
                   BigDecimal saldoDisponible, boolean estado, String clienteId) {
        this.id = id;
        this.numeroCuenta = numeroCuenta;
        this.tipoCuenta = tipoCuenta;
        this.saldoInicial = saldoInicial;
        this.saldoDisponible = saldoDisponible;
        this.estado = estado;
        this.clienteId = clienteId;
    }

    public static Cuenta abrir(String numeroCuenta, TipoCuenta tipoCuenta, BigDecimal saldoInicial,
                               boolean estado, String clienteId) {
        if (numeroCuenta == null || !NUMERO.matcher(numeroCuenta).matches()) {
            throw new ReglaNegocioException("El número de cuenta debe tener entre 6 y 20 dígitos");
        }
        if (tipoCuenta == null) {
            throw new ReglaNegocioException("El tipo de cuenta es obligatorio");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new ReglaNegocioException("El cliente es obligatorio");
        }
        BigDecimal inicial = Dinero.normalizar(saldoInicial, "saldoInicial");
        if (inicial.signum() < 0) {
            throw new ReglaNegocioException("El saldo inicial no puede ser negativo");
        }
        return new Cuenta(null, numeroCuenta, tipoCuenta, inicial, inicial, estado, clienteId);
    }

    public static Cuenta reconstituir(Long id, String numeroCuenta, TipoCuenta tipoCuenta, BigDecimal saldoInicial,
                                      BigDecimal saldoDisponible, boolean estado, String clienteId) {
        return new Cuenta(id, numeroCuenta, tipoCuenta, saldoInicial, saldoDisponible, estado, clienteId);
    }

    public Movimiento registrarMovimiento(BigDecimal valor, LocalDateTime fecha, String descripcion,
                                          String idempotencyKey) {
        if (!estado) {
            throw new CuentaInactivaException(numeroCuenta);
        }
        BigDecimal monto = Dinero.normalizar(valor, "valor");
        if (monto.signum() == 0) {
            throw new ReglaNegocioException("El valor del movimiento no puede ser cero");
        }
        BigDecimal nuevoSaldo = saldoDisponible.add(monto);
        if (nuevoSaldo.signum() < 0) {
            throw new SaldoNoDisponibleException(numeroCuenta);
        }
        this.saldoDisponible = nuevoSaldo;
        return Movimiento.nuevo(id, numeroCuenta, fecha, monto, nuevoSaldo, descripcion, idempotencyKey);
    }

    public void actualizar(TipoCuenta nuevoTipo, boolean nuevoEstado) {
        if (nuevoTipo == null) {
            throw new ReglaNegocioException("El tipo de cuenta es obligatorio");
        }
        this.tipoCuenta = nuevoTipo;
        this.estado = nuevoEstado;
    }

    public Long getId() {
        return id;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public TipoCuenta getTipoCuenta() {
        return tipoCuenta;
    }

    public BigDecimal getSaldoInicial() {
        return saldoInicial;
    }

    public BigDecimal getSaldoDisponible() {
        return saldoDisponible;
    }

    public boolean isEstado() {
        return estado;
    }

    public String getClienteId() {
        return clienteId;
    }
}
