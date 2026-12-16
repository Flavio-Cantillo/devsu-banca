package com.devsu.banca.clientes.application.port.in;

import com.devsu.banca.clientes.application.Pagina;
import com.devsu.banca.clientes.domain.model.Cliente;

public interface GestionarClienteUseCase {

    Cliente crear(CrearClienteComando comando);

    Cliente obtener(String clienteId);

    Pagina<Cliente> listar(int pagina, int tamano);

    Cliente actualizar(String clienteId, ActualizarClienteComando comando);

    Cliente actualizarParcialmente(String clienteId, ParcialClienteComando comando);

    void eliminar(String clienteId);
}
