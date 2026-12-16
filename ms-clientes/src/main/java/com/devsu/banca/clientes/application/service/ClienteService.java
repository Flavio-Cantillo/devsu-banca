package com.devsu.banca.clientes.application.service;

import com.devsu.banca.clientes.application.Pagina;
import com.devsu.banca.clientes.application.event.ClienteEvento;
import com.devsu.banca.clientes.application.event.TipoEventoCliente;
import com.devsu.banca.clientes.application.port.in.ActualizarClienteComando;
import com.devsu.banca.clientes.application.port.in.CrearClienteComando;
import com.devsu.banca.clientes.application.port.in.GestionarClienteUseCase;
import com.devsu.banca.clientes.application.port.in.ParcialClienteComando;
import com.devsu.banca.clientes.application.port.out.CifradorContrasenaPort;
import com.devsu.banca.clientes.application.port.out.ClienteEventosPort;
import com.devsu.banca.clientes.application.port.out.ClienteRepositoryPort;
import com.devsu.banca.clientes.domain.exception.ClienteNoEncontradoException;
import com.devsu.banca.clientes.domain.exception.IdentificacionDuplicadaException;
import com.devsu.banca.clientes.domain.exception.ReglaNegocioException;
import com.devsu.banca.clientes.domain.model.Cliente;
import com.devsu.banca.clientes.domain.model.DatosPersona;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;

@Service
@Transactional
public class ClienteService implements GestionarClienteUseCase {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);
    private static final int LONGITUD_MINIMA_CONTRASENA = 4;
    private static final int LONGITUD_MAXIMA_CONTRASENA = 72;
    private static final int BYTES_MAXIMOS_BCRYPT = 72;

    private final ClienteRepositoryPort repositorio;
    private final CifradorContrasenaPort cifrador;
    private final ClienteEventosPort eventos;
    private final Clock clock;

    public ClienteService(ClienteRepositoryPort repositorio, CifradorContrasenaPort cifrador,
                          ClienteEventosPort eventos, Clock clock) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.eventos = eventos;
        this.clock = clock;
    }

    @Override
    public Cliente crear(CrearClienteComando comando) {
        String identificacion = comando.datos().identificacion() == null ? null : comando.datos().identificacion().trim();
        if (identificacion != null && repositorio.existeIdentificacion(identificacion)) {
            throw new IdentificacionDuplicadaException(identificacion);
        }
        Cliente cliente = Cliente.nuevo(comando.datos(), cifrarValidando(comando.contrasena()));
        if (Boolean.FALSE.equals(comando.estado())) {
            cliente.desactivar();
        }
        Cliente guardado = repositorio.guardar(cliente);
        eventos.publicar(ClienteEvento.de(TipoEventoCliente.CLIENTE_CREADO, guardado, clock));
        log.info("Cliente creado clienteId={}", guardado.getClienteId());
        return guardado;
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente obtener(String clienteId) {
        return buscar(clienteId);
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<Cliente> listar(int pagina, int tamano) {
        return repositorio.listar(pagina, tamano);
    }

    @Override
    public Cliente actualizar(String clienteId, ActualizarClienteComando comando) {
        Cliente cliente = buscar(clienteId);
        cliente.actualizarDatos(comando.datos());
        if (comando.contrasena() != null) {
            cliente.cambiarContrasena(cifrarValidando(comando.contrasena()));
        }
        cliente.cambiarEstado(comando.estado());
        return guardarYNotificar(cliente, TipoEventoCliente.CLIENTE_ACTUALIZADO);
    }

    @Override
    public Cliente actualizarParcialmente(String clienteId, ParcialClienteComando comando) {
        Cliente cliente = buscar(clienteId);
        DatosPersona datos = new DatosPersona(
                valorO(comando.nombre(), cliente.getNombre()),
                valorO(comando.genero(), cliente.getGenero()),
                valorO(comando.edad(), cliente.getEdad()),
                cliente.getIdentificacion(),
                valorO(comando.direccion(), cliente.getDireccion()),
                valorO(comando.telefono(), cliente.getTelefono()));
        cliente.actualizarDatos(datos);
        if (comando.contrasena() != null) {
            cliente.cambiarContrasena(cifrarValidando(comando.contrasena()));
        }
        if (comando.estado() != null) {
            cliente.cambiarEstado(comando.estado());
        }
        return guardarYNotificar(cliente, TipoEventoCliente.CLIENTE_ACTUALIZADO);
    }

    @Override
    public void eliminar(String clienteId) {
        Cliente cliente = buscar(clienteId);
        cliente.eliminar();
        guardarYNotificar(cliente, TipoEventoCliente.CLIENTE_ELIMINADO);
        log.info("Cliente eliminado (baja lógica) clienteId={}", clienteId);
    }

    private Cliente guardarYNotificar(Cliente cliente, TipoEventoCliente tipo) {
        Cliente guardado = repositorio.guardar(cliente);
        eventos.publicar(ClienteEvento.de(tipo, guardado, clock));
        return guardado;
    }

    private Cliente buscar(String clienteId) {
        return repositorio.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
    }

    private String cifrarValidando(String contrasena) {
        if (contrasena == null || contrasena.isBlank()
                || contrasena.length() < LONGITUD_MINIMA_CONTRASENA
                || contrasena.length() > LONGITUD_MAXIMA_CONTRASENA) {
            throw new ReglaNegocioException("La contraseña debe tener entre " + LONGITUD_MINIMA_CONTRASENA + " y "
                    + LONGITUD_MAXIMA_CONTRASENA + " caracteres");
        }
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS_BCRYPT) {
            throw new ReglaNegocioException("La contraseña es demasiado larga: con tildes, \"ñ\" u otros símbolos "
                    + "admite menos de " + LONGITUD_MAXIMA_CONTRASENA + " caracteres");
        }
        return cifrador.cifrar(contrasena);
    }

    private static <T> T valorO(T nuevo, T actual) {
        return nuevo != null ? nuevo : actual;
    }
}
