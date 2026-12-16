package com.devsu.banca.clientes.domain.model;

import com.devsu.banca.clientes.domain.exception.ReglaNegocioException;

import java.util.UUID;

public class Cliente extends Persona {

    private final String clienteId;
    private String contrasena;
    private boolean estado;
    private boolean eliminado;
    private final Long version;

    private Cliente(Long id, String clienteId, DatosPersona datos, String contrasena,
                    boolean estado, boolean eliminado, Long version) {
        super(id, datos);
        if (clienteId == null || clienteId.isBlank()) {
            throw new ReglaNegocioException("El clienteId es obligatorio");
        }
        this.clienteId = clienteId;
        this.contrasena = validarContrasenaCifrada(contrasena);
        this.estado = estado;
        this.eliminado = eliminado;
        this.version = version;
    }

    public static Cliente nuevo(DatosPersona datos, String contrasenaCifrada) {
        return new Cliente(null, UUID.randomUUID().toString(), datos, contrasenaCifrada, true, false, null);
    }

    public static Cliente reconstituir(Long id, String clienteId, DatosPersona datos, String contrasenaCifrada,
                                       boolean estado, boolean eliminado, Long version) {
        return new Cliente(id, clienteId, datos, contrasenaCifrada, estado, eliminado, version);
    }

    public void actualizarDatos(DatosPersona datos) {
        verificarNoEliminado();
        aplicarDatosPersonales(datos);
    }

    public void cambiarContrasena(String contrasenaCifrada) {
        verificarNoEliminado();
        this.contrasena = validarContrasenaCifrada(contrasenaCifrada);
    }

    public void activar() {
        verificarNoEliminado();
        this.estado = true;
    }

    public void desactivar() {
        verificarNoEliminado();
        this.estado = false;
    }

    public void cambiarEstado(boolean activo) {
        if (activo) {
            activar();
        } else {
            desactivar();
        }
    }

    public void eliminar() {
        verificarNoEliminado();
        this.estado = false;
        this.eliminado = true;
    }

    private void verificarNoEliminado() {
        if (eliminado) {
            throw new ReglaNegocioException("El cliente fue eliminado y no admite cambios");
        }
    }

    private static String validarContrasenaCifrada(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria");
        }
        return valor;
    }

    public String getClienteId() {
        return clienteId;
    }

    public String getContrasena() {
        return contrasena;
    }

    public boolean isEstado() {
        return estado;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    public Long getVersion() {
        return version;
    }
}
