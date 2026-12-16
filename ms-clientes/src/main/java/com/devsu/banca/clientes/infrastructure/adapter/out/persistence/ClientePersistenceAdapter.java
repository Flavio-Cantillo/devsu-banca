package com.devsu.banca.clientes.infrastructure.adapter.out.persistence;

import com.devsu.banca.clientes.application.Pagina;
import com.devsu.banca.clientes.application.port.out.ClienteRepositoryPort;
import com.devsu.banca.clientes.domain.exception.ClienteNoEncontradoException;
import com.devsu.banca.clientes.domain.model.Cliente;
import com.devsu.banca.clientes.domain.model.DatosPersona;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ClientePersistenceAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository jpa;

    public ClientePersistenceAdapter(ClienteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        ClienteEntity entidad = cliente.getId() == null
                ? nuevaEntidad(cliente)
                : jpa.findById(cliente.getId()).orElseThrow(() -> new ClienteNoEncontradoException(cliente.getClienteId()));
        copiarCambios(cliente, entidad);
        return aDominio(jpa.saveAndFlush(entidad));
    }

    @Override
    public Optional<Cliente> buscarPorClienteId(String clienteId) {
        return jpa.findByClienteIdAndEliminadoFalse(clienteId).map(ClientePersistenceAdapter::aDominio);
    }

    @Override
    public boolean existeIdentificacion(String identificacion) {
        return jpa.existsByIdentificacion(identificacion);
    }

    @Override
    public Pagina<Cliente> listar(int pagina, int tamano) {
        Page<ClienteEntity> resultado = jpa.findByEliminadoFalse(PageRequest.of(pagina, tamano, Sort.by("id")));
        return new Pagina<>(resultado.map(ClientePersistenceAdapter::aDominio).getContent(),
                resultado.getNumber(), resultado.getSize(), resultado.getTotalElements(), resultado.getTotalPages());
    }

    private static ClienteEntity nuevaEntidad(Cliente cliente) {
        ClienteEntity entidad = new ClienteEntity();
        entidad.setClienteId(cliente.getClienteId());
        entidad.setIdentificacion(cliente.getIdentificacion());
        return entidad;
    }

    private static void copiarCambios(Cliente cliente, ClienteEntity entidad) {
        entidad.setNombre(cliente.getNombre());
        entidad.setGenero(cliente.getGenero());
        entidad.setEdad(cliente.getEdad());
        entidad.setDireccion(cliente.getDireccion());
        entidad.setTelefono(cliente.getTelefono());
        entidad.setContrasena(cliente.getContrasena());
        entidad.setEstado(cliente.isEstado());
        entidad.setEliminado(cliente.isEliminado());
    }

    static Cliente aDominio(ClienteEntity e) {
        DatosPersona datos = new DatosPersona(e.getNombre(), e.getGenero(), e.getEdad(),
                e.getIdentificacion(), e.getDireccion(), e.getTelefono());
        return Cliente.reconstituir(e.getId(), e.getClienteId(), datos, e.getContrasena(),
                e.isEstado(), e.isEliminado(), e.getVersion());
    }
}
