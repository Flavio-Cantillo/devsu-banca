package com.devsu.banca.cuentas.domain.model;

import com.devsu.banca.cuentas.domain.exception.ReglaNegocioException;

import java.math.BigDecimal;

public final class Dinero {

    public static final int ESCALA = 2;
    public static final BigDecimal MAXIMO = new BigDecimal("9999999999999.99");

    private Dinero() {
    }

    public static BigDecimal normalizar(BigDecimal valor, String campo) {
        if (valor == null) {
            throw new ReglaNegocioException("El campo " + campo + " es obligatorio");
        }
        BigDecimal sinCeros = valor.stripTrailingZeros();
        if (sinCeros.scale() > ESCALA) {
            throw new ReglaNegocioException("El campo " + campo + " admite máximo 2 decimales");
        }
        if (valor.abs().compareTo(MAXIMO) > 0) {
            throw new ReglaNegocioException("El campo " + campo + " excede el máximo permitido");
        }
        return valor.setScale(ESCALA);
    }
}
