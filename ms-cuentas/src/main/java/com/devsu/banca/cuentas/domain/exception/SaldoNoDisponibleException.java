package com.devsu.banca.cuentas.domain.exception;

public class SaldoNoDisponibleException extends ReglaNegocioException {

    public static final String MENSAJE = "Saldo no disponible";

    private final String numeroCuenta;

    public SaldoNoDisponibleException(String numeroCuenta) {
        super(MENSAJE);
        this.numeroCuenta = numeroCuenta;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }
}
