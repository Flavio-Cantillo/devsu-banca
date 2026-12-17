package com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.cuentas.application.port.in.CuentaVista;
import com.devsu.banca.cuentas.domain.model.Cuenta;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public final class CuentaDtos {

    private CuentaDtos() {
    }

    public record CrearRequest(
            @NotBlank @Pattern(regexp = "^[0-9]{6,20}$", message = "debe tener entre 6 y 20 dígitos") String numeroCuenta,
            @NotNull TipoCuenta tipoCuenta,
            @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal saldoInicial,
            Boolean estado,
            @NotBlank String clienteId) {
    }

    public record ActualizarRequest(@NotNull TipoCuenta tipoCuenta, @NotNull Boolean estado) {
    }

    public record PatchRequest(TipoCuenta tipoCuenta, Boolean estado) {
    }

    public record Response(
            String numeroCuenta,
            TipoCuenta tipoCuenta,
            BigDecimal saldoInicial,
            BigDecimal saldoDisponible,
            boolean estado,
            String clienteId,
            String cliente) {

        public static Response de(CuentaVista vista) {
            Cuenta c = vista.cuenta();
            return new Response(c.getNumeroCuenta(), c.getTipoCuenta(), c.getSaldoInicial(), c.getSaldoDisponible(),
                    c.isEstado(), c.getClienteId(), vista.nombreCliente());
        }
    }
}
