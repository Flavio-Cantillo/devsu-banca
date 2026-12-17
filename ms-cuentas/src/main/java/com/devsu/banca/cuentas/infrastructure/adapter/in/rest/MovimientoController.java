package com.devsu.banca.cuentas.infrastructure.adapter.in.rest;

import com.devsu.banca.cuentas.application.port.in.GestionarMovimientoUseCase;
import com.devsu.banca.cuentas.application.port.in.RegistrarMovimientoComando;
import com.devsu.banca.cuentas.application.port.in.ResultadoMovimiento;
import com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto.MovimientoDtos;
import com.devsu.banca.cuentas.infrastructure.adapter.in.rest.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/movimientos")
@Tag(name = "Movimientos", description = "F1, F2 y F3: registro y consulta de movimientos")
public class MovimientoController {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private final GestionarMovimientoUseCase movimientos;

    public MovimientoController(GestionarMovimientoUseCase movimientos) {
        this.movimientos = movimientos;
    }

    @PostMapping
    @Operation(summary = "Registrar un movimiento (valor positivo = depósito, negativo = retiro)")
    public ResponseEntity<MovimientoDtos.Response> registrar(
            @Parameter(description = "Clave única por operación para evitar débitos duplicados en reintentos")
            @RequestHeader(name = IDEMPOTENCY_KEY, required = false)
            @Pattern(regexp = "^[A-Za-z0-9-]{8,64}$", message = "debe tener entre 8 y 64 caracteres [A-Za-z0-9-]")
            String idempotencyKey,
            @Valid @RequestBody MovimientoDtos.RegistrarRequest request) {
        ResultadoMovimiento resultado = movimientos.registrar(new RegistrarMovimientoComando(
                request.numeroCuenta(), request.valor(), request.descripcion(), idempotencyKey));
        MovimientoDtos.Response cuerpo = MovimientoDtos.Response.de(resultado.movimiento());
        if (resultado.repetido()) {
            return ResponseEntity.ok().header(IDEMPOTENT_REPLAYED, "true").body(cuerpo);
        }
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cuerpo.id()).toUri();
        return ResponseEntity.created(ubicacion).body(cuerpo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un movimiento")
    public MovimientoDtos.Response obtener(@PathVariable Long id) {
        return MovimientoDtos.Response.de(movimientos.obtener(id));
    }

    @GetMapping
    @Operation(summary = "Listar movimientos (más recientes primero), opcionalmente por cuenta")
    public PaginaResponse<MovimientoDtos.Response> listar(
            @RequestParam(required = false) String numeroCuenta,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return PaginaResponse.de(movimientos.listar(numeroCuenta, pagina, tamano), MovimientoDtos.Response::de);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar la descripción del movimiento (monto, fecha y saldo son inmutables)")
    public MovimientoDtos.Response actualizar(@PathVariable Long id,
                                              @Valid @RequestBody MovimientoDtos.ActualizarRequest request) {
        return MovimientoDtos.Response.de(movimientos.actualizarDescripcion(id, request.descripcion()));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Actualizar parcialmente el movimiento (solo descripción)")
    public MovimientoDtos.Response actualizarParcialmente(@PathVariable Long id,
                                                          @Valid @RequestBody MovimientoDtos.ActualizarRequest request) {
        return actualizar(id, request);
    }
}
