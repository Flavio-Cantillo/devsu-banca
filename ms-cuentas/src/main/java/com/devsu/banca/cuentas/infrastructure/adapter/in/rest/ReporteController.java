package com.devsu.banca.cuentas.infrastructure.adapter.in.rest;

import com.devsu.banca.cuentas.application.port.in.GenerarEstadoCuentaUseCase;
import com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto.ReporteDtos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes", description = "F4: estado de cuenta por cliente y rango de fechas")
public class ReporteController {

    private final GenerarEstadoCuentaUseCase reportes;

    public ReporteController(GenerarEstadoCuentaUseCase reportes) {
        this.reportes = reportes;
    }

    @GetMapping
    @Operation(summary = "Estado de cuenta de un cliente en un rango de fechas")
    public ReporteDtos.EstadoCuentaResponse estadoDeCuenta(
            @Parameter(description = "Rango yyyy-MM-dd,yyyy-MM-dd", example = "2022-02-01,2022-02-28")
            @RequestParam("fecha") String fecha,
            @Parameter(description = "clienteId del titular") @RequestParam("cliente") String cliente) {
        LocalDate[] rango = parsearRango(fecha);
        return ReporteDtos.EstadoCuentaResponse.de(reportes.generar(cliente, rango[0], rango[1]));
    }

    static LocalDate[] parsearRango(String valor) {
        String[] partes = valor.split(",");
        if (partes.length < 1 || partes.length > 2) {
            throw new ParametroInvalidoException("fecha debe tener el formato yyyy-MM-dd,yyyy-MM-dd");
        }
        try {
            LocalDate desde = LocalDate.parse(partes[0].trim());
            LocalDate hasta = partes.length == 2 ? LocalDate.parse(partes[1].trim()) : desde;
            return new LocalDate[]{desde, hasta};
        } catch (DateTimeParseException e) {
            throw new ParametroInvalidoException("fecha debe tener el formato yyyy-MM-dd,yyyy-MM-dd");
        }
    }
}
