package com.devsu.banca.cuentas.infrastructure.adapter.in.rest;

import com.devsu.banca.cuentas.application.port.in.CrearCuentaComando;
import com.devsu.banca.cuentas.application.port.in.CuentaVista;
import com.devsu.banca.cuentas.application.port.in.GestionarCuentaUseCase;
import com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto.CuentaDtos;
import com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/cuentas")
@Tag(name = "Cuentas", description = "F1: CRU de cuentas")
public class CuentaController {

    private final GestionarCuentaUseCase cuentas;

    public CuentaController(GestionarCuentaUseCase cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping
    @Operation(summary = "Abrir una cuenta para un cliente existente")
    public ResponseEntity<CuentaDtos.Response> crear(@Valid @RequestBody CuentaDtos.CrearRequest request) {
        CuentaVista creada = cuentas.crear(new CrearCuentaComando(request.numeroCuenta(), request.tipoCuenta(),
                request.saldoInicial(), request.estado(), request.clienteId()));
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{numero}").buildAndExpand(creada.cuenta().getNumeroCuenta()).toUri();
        return ResponseEntity.created(ubicacion).body(CuentaDtos.Response.de(creada));
    }

    @GetMapping("/{numeroCuenta}")
    @Operation(summary = "Consultar una cuenta")
    public CuentaDtos.Response obtener(@PathVariable String numeroCuenta) {
        return CuentaDtos.Response.de(cuentas.obtener(numeroCuenta));
    }

    @GetMapping
    @Operation(summary = "Listar cuentas, opcionalmente filtradas por cliente")
    public PaginaResponse<CuentaDtos.Response> listar(
            @RequestParam(required = false) String clienteId,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return PaginaResponse.de(cuentas.listar(clienteId, pagina, tamano), CuentaDtos.Response::de);
    }

    @PutMapping("/{numeroCuenta}")
    @Operation(summary = "Actualizar tipo y estado de la cuenta")
    public CuentaDtos.Response actualizar(@PathVariable String numeroCuenta,
                                          @Valid @RequestBody CuentaDtos.ActualizarRequest request) {
        return CuentaDtos.Response.de(cuentas.actualizar(numeroCuenta, request.tipoCuenta(), request.estado()));
    }

    @PatchMapping("/{numeroCuenta}")
    @Operation(summary = "Actualizar parcialmente la cuenta (p. ej. activar o desactivar)")
    public CuentaDtos.Response actualizarParcialmente(@PathVariable String numeroCuenta,
                                                      @RequestBody CuentaDtos.PatchRequest request) {
        return CuentaDtos.Response.de(cuentas.actualizarParcialmente(numeroCuenta, request.tipoCuenta(), request.estado()));
    }
}
