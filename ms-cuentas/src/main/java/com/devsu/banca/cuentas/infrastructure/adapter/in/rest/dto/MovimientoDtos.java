package com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.cuentas.domain.model.Movimiento;
import com.devsu.banca.cuentas.domain.model.TipoMovimiento;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class MovimientoDtos {

    private MovimientoDtos() {
    }

    public record RegistrarRequest(
            @NotBlank String numeroCuenta,
            @NotNull @Digits(integer = 13, fraction = 2) BigDecimal valor,
            @Size(max = 200) String descripcion) {
    }

    public record ActualizarRequest(@NotBlank @Size(max = 200) String descripcion) {
    }

    public record Response(
            Long id,
            LocalDateTime fecha,
            String numeroCuenta,
            TipoMovimiento tipoMovimiento,
            BigDecimal valor,
            BigDecimal saldo,
            String descripcion) {

        public static Response de(Movimiento m) {
            return new Response(m.getId(), m.getFecha(), m.getNumeroCuenta(), m.getTipo(), m.getValor(),
                    m.getSaldo(), m.getDescripcion());
        }
    }
}
