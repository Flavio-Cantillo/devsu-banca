package com.devsu.banca.clientes.application.port.out;

import com.devsu.banca.clientes.application.Pagina;
import com.devsu.banca.clientes.domain.model.Cliente;

import java.util.Optional;

public interface ClienteRepositoryPort {

    Cliente guardar(Cliente cliente);

    Optional<Cliente> buscarPorClienteId(String clienteId);

    boolean existeIdentificacion(String identificacion);

    Pagina<Cliente> listar(int pagina, int tamano);
}
