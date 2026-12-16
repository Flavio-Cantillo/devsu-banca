package com.devsu.banca.clientes.infrastructure.adapter.in.rest;

import com.devsu.banca.clientes.application.port.in.ActualizarClienteComando;
import com.devsu.banca.clientes.application.port.in.CrearClienteComando;
import com.devsu.banca.clientes.application.port.in.GestionarClienteUseCase;
import com.devsu.banca.clientes.application.port.in.ParcialClienteComando;
import com.devsu.banca.clientes.domain.model.Cliente;
import com.devsu.banca.clientes.domain.model.DatosPersona;
import com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto.ClienteCreateRequest;
import com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto.ClientePatchRequest;
import com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto.ClienteResponse;
import com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto.ClienteUpdateRequest;
import com.devsu.banca.clientes.infrastructure.adapter.in.rest.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "F1: CRUD de clientes")
public class ClienteController {

    private final GestionarClienteUseCase clientes;

    public ClienteController(GestionarClienteUseCase clientes) {
        this.clientes = clientes;
    }

    @PostMapping
    @Operation(summary = "Crear cliente")
    public ResponseEntity<ClienteResponse> crear(@Valid @RequestBody ClienteCreateRequest request) {
        DatosPersona datos = new DatosPersona(request.nombre(), request.genero(), request.edad(),
                request.identificacion(), request.direccion(), request.telefono());
        Cliente creado = clientes.crear(new CrearClienteComando(datos, request.contrasena(), request.estado()));
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{clienteId}").buildAndExpand(creado.getClienteId()).toUri();
        return ResponseEntity.created(ubicacion).body(ClienteResponse.de(creado));
    }

    @GetMapping("/{clienteId}")
    @Operation(summary = "Consultar cliente por clienteId")
    public ClienteResponse obtener(@PathVariable String clienteId) {
        return ClienteResponse.de(clientes.obtener(clienteId));
    }

    @GetMapping
    @Operation(summary = "Listar clientes (paginado)")
    public PaginaResponse<ClienteResponse> listar(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return PaginaResponse.de(clientes.listar(pagina, tamano), ClienteResponse::de);
    }

    @PutMapping("/{clienteId}")
    @Operation(summary = "Reemplazar los datos del cliente")
    public ClienteResponse actualizar(@PathVariable String clienteId, @Valid @RequestBody ClienteUpdateRequest request) {
        DatosPersona datos = new DatosPersona(request.nombre(), request.genero(), request.edad(),
                request.identificacion(), request.direccion(), request.telefono());
        return ClienteResponse.de(clientes.actualizar(clienteId,
                new ActualizarClienteComando(datos, request.contrasena(), request.estado())));
    }

    @PatchMapping("/{clienteId}")
    @Operation(summary = "Actualizar parcialmente el cliente")
    public ClienteResponse actualizarParcialmente(@PathVariable String clienteId,
                                                  @Valid @RequestBody ClientePatchRequest request) {
        return ClienteResponse.de(clientes.actualizarParcialmente(clienteId, new ParcialClienteComando(
                request.nombre(), request.genero(), request.edad(), request.direccion(),
                request.telefono(), request.contrasena(), request.estado())));
    }

    @DeleteMapping("/{clienteId}")
    @Operation(summary = "Eliminar cliente (baja lógica)")
    public ResponseEntity<Void> eliminar(@PathVariable String clienteId) {
        clientes.eliminar(clienteId);
        return ResponseEntity.noContent().build();
    }
}
