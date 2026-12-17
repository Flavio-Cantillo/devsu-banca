package com.devsu.banca.cuentas.domain.model;

import com.devsu.banca.cuentas.domain.exception.ReglaNegocioException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Movimiento {

    private static final int MAX_DESCRIPCION = 200;

    private final Long id;
    private final Long cuentaId;
    private final String numeroCuenta;
    private final LocalDateTime fecha;
    private final TipoMovimiento tipo;
    private final BigDecimal valor;
    private final BigDecimal saldo;
    private String descripcion;
    private final String idempotencyKey;

    private Movimiento(Long id, Long cuentaId, String numeroCuenta, LocalDateTime fecha, TipoMovimiento tipo,
                       BigDecimal valor, BigDecimal saldo, String descripcion, String idempotencyKey) {
        this.id = id;
        this.cuentaId = cuentaId;
        this.numeroCuenta = numeroCuenta;
        this.fecha = fecha;
        this.tipo = tipo;
        this.valor = valor;
        this.saldo = saldo;
        this.descripcion = validarDescripcion(descripcion);
        this.idempotencyKey = idempotencyKey;
    }

    static Movimiento nuevo(Long cuentaId, String numeroCuenta, LocalDateTime fecha, BigDecimal valor,
                            BigDecimal saldo, String descripcion, String idempotencyKey) {
        String texto = descripcion == null || descripcion.isBlank()
                ? (valor.signum() >= 0 ? "Depósito de " : "Retiro de ") + valor.abs().toPlainString()
                : descripcion;
        return new Movimiento(null, cuentaId, numeroCuenta, fecha, TipoMovimiento.segun(valor), valor, saldo,
                texto, idempotencyKey);
    }

    public static Movimiento reconstituir(Long id, Long cuentaId, String numeroCuenta, LocalDateTime fecha,
                                          TipoMovimiento tipo, BigDecimal valor, BigDecimal saldo,
                                          String descripcion, String idempotencyKey) {
        return new Movimiento(id, cuentaId, numeroCuenta, fecha, tipo, valor, saldo, descripcion, idempotencyKey);
    }

    public void actualizarDescripcion(String nuevaDescripcion) {
        if (nuevaDescripcion == null || nuevaDescripcion.isBlank()) {
            throw new ReglaNegocioException("La descripción es obligatoria");
        }
        this.descripcion = validarDescripcion(nuevaDescripcion);
    }

    public BigDecimal saldoAnterior() {
        return saldo.subtract(valor);
    }

    public boolean correspondeA(Long otraCuentaId, BigDecimal otroValor) {
        return cuentaId.equals(otraCuentaId) && valor.compareTo(otroValor) == 0;
    }

    private static String validarDescripcion(String descripcion) {
        if (descripcion != null && descripcion.trim().length() > MAX_DESCRIPCION) {
            throw new ReglaNegocioException("La descripción admite máximo 200 caracteres");
        }
        return descripcion == null ? null : descripcion.trim();
    }

    public Long getId() {
        return id;
    }

    public Long getCuentaId() {
        return cuentaId;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public TipoMovimiento getTipo() {
        return tipo;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
