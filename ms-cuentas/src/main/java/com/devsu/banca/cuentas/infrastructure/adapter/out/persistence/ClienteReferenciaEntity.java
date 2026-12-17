package com.devsu.banca.cuentas.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "cliente_referencia")
public class ClienteReferenciaEntity {

    @Id
    @Column(name = "cliente_id", length = 36)
    private String clienteId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 20)
    private String identificacion;

    @Column(nullable = false)
    private boolean estado;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @Column(name = "ultimo_evento_en")
    private Instant ultimoEventoEn;

    protected ClienteReferenciaEntity() {
    }

    public ClienteReferenciaEntity(String clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteId() {
        return clienteId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getIdentificacion() {
        return identificacion;
    }

    public void setIdentificacion(String identificacion) {
        this.identificacion = identificacion;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public void setActualizadoEn(Instant actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    public Instant getUltimoEventoEn() {
        return ultimoEventoEn;
    }

    public void setUltimoEventoEn(Instant ultimoEventoEn) {
        this.ultimoEventoEn = ultimoEventoEn;
    }
}
