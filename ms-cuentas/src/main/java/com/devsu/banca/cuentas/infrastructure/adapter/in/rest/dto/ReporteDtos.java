package com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto;

import com.devsu.banca.cuentas.application.port.in.EstadoCuenta;
import com.devsu.banca.cuentas.domain.model.Movimiento;
import com.devsu.banca.cuentas.domain.model.TipoCuenta;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class ReporteDtos {

    private ReporteDtos() {
    }

    @JsonPropertyOrder({"cliente", "desde", "hasta", "cuentas", "movimientos"})
    public record EstadoCuentaResponse(
            String cliente,
            LocalDate desde,
            LocalDate hasta,
            List<ResumenCuenta> cuentas,
            List<FilaDetalle> movimientos) {

        public static EstadoCuentaResponse de(EstadoCuenta e) {
            List<ResumenCuenta> cuentas = e.cuentas().stream().map(ResumenCuenta::de).toList();
            return new EstadoCuentaResponse(e.nombreCliente(), e.desde(), e.hasta(), cuentas, FilaDetalle.de(e));
        }
    }

    @JsonPropertyOrder({"Numero Cuenta", "Tipo", "Saldo Apertura", "Estado", "Saldo Disponible"})
    public record ResumenCuenta(
            @JsonProperty("Numero Cuenta") String numeroCuenta,
            @JsonProperty("Tipo") String tipo,
            @JsonProperty("Saldo Apertura") BigDecimal saldoApertura,
            @JsonProperty("Estado") boolean estado,
            @JsonProperty("Saldo Disponible") BigDecimal saldoDisponible) {

        static ResumenCuenta de(EstadoCuenta.CuentaConMovimientos c) {
            return new ResumenCuenta(c.numeroCuenta(), capitalizar(c.tipoCuenta()), c.saldoApertura(), c.estado(),
                    c.saldoAlCierre());
        }
    }

    @JsonPropertyOrder({"Fecha", "Cliente", "Numero Cuenta", "Tipo", "Saldo Inicial", "Estado", "Movimiento",
            "Saldo Disponible"})
    public record FilaDetalle(
            @JsonProperty("Fecha") @JsonFormat(pattern = "d/M/yyyy") LocalDate fecha,
            @JsonProperty("Cliente") String cliente,
            @JsonProperty("Numero Cuenta") String numeroCuenta,
            @JsonProperty("Tipo") String tipo,
            @JsonProperty("Saldo Inicial") BigDecimal saldoInicial,
            @JsonProperty("Estado") boolean estado,
            @JsonProperty("Movimiento") BigDecimal movimiento,
            @JsonProperty("Saldo Disponible") BigDecimal saldoDisponible) {

        static List<FilaDetalle> de(EstadoCuenta e) {
            List<FilaDetalle> filas = new ArrayList<>();
            for (EstadoCuenta.CuentaConMovimientos cuenta : e.cuentas()) {
                for (Movimiento m : cuenta.movimientos()) {
                    filas.add(new FilaDetalle(m.getFecha().toLocalDate(), e.nombreCliente(), cuenta.numeroCuenta(),
                            capitalizar(cuenta.tipoCuenta()), m.saldoAnterior(), cuenta.estado(),
                            m.getValor(), m.getSaldo()));
                }
            }
            return filas;
        }
    }

    private static String capitalizar(TipoCuenta tipo) {
        String nombre = tipo.name();
        return nombre.charAt(0) + nombre.substring(1).toLowerCase();
    }
}
