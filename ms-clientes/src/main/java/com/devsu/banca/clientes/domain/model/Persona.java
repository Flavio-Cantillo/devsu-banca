package com.devsu.banca.clientes.domain.model;

import com.devsu.banca.clientes.domain.exception.ReglaNegocioException;

import java.util.regex.Pattern;

public abstract class Persona {

    public static final int EDAD_MINIMA = 18;
    public static final int EDAD_MAXIMA = 120;

    private static final Pattern IDENTIFICACION = Pattern.compile("^[A-Za-z0-9]{5,20}$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9]{7,15}$");

    private final Long id;
    private final String identificacion;
    private String nombre;
    private Genero genero;
    private Integer edad;
    private String direccion;
    private String telefono;

    protected Persona(Long id, DatosPersona datos) {
        this.id = id;
        this.identificacion = validarIdentificacion(datos.identificacion());
        aplicarDatosPersonales(datos);
    }

    protected final void aplicarDatosPersonales(DatosPersona datos) {
        if (datos.identificacion() != null && !identificacion.equals(datos.identificacion().trim())) {
            throw new ReglaNegocioException("La identificación de una persona no puede modificarse");
        }
        this.nombre = validarNombre(datos.nombre());
        this.genero = requerido(datos.genero(), "El género es obligatorio");
        this.edad = validarEdad(datos.edad());
        this.direccion = validarTexto(datos.direccion(), 200, "La dirección es obligatoria (máximo 200 caracteres)");
        this.telefono = validarTelefono(datos.telefono());
    }

    private static String validarIdentificacion(String valor) {
        String limpio = valor == null ? null : valor.trim();
        if (limpio == null || !IDENTIFICACION.matcher(limpio).matches()) {
            throw new ReglaNegocioException("La identificación debe tener entre 5 y 20 caracteres alfanuméricos");
        }
        return limpio;
    }

    private static String validarNombre(String valor) {
        String limpio = valor == null ? null : valor.trim().replaceAll("\\s+", " ");
        if (limpio == null || limpio.length() < 3 || limpio.length() > 100) {
            throw new ReglaNegocioException("El nombre debe tener entre 3 y 100 caracteres");
        }
        return limpio;
    }

    private static Integer validarEdad(Integer valor) {
        if (valor == null || valor < EDAD_MINIMA || valor > EDAD_MAXIMA) {
            throw new ReglaNegocioException("El titular debe ser mayor de edad (entre " + EDAD_MINIMA + " y " + EDAD_MAXIMA + " años)");
        }
        return valor;
    }

    private static String validarTelefono(String valor) {
        String limpio = valor == null ? null : valor.trim();
        if (limpio == null || !TELEFONO.matcher(limpio).matches()) {
            throw new ReglaNegocioException("El teléfono debe tener entre 7 y 15 dígitos");
        }
        return limpio;
    }

    private static String validarTexto(String valor, int maximo, String mensaje) {
        String limpio = valor == null ? null : valor.trim();
        if (limpio == null || limpio.isEmpty() || limpio.length() > maximo) {
            throw new ReglaNegocioException(mensaje);
        }
        return limpio;
    }

    private static <T> T requerido(T valor, String mensaje) {
        if (valor == null) {
            throw new ReglaNegocioException(mensaje);
        }
        return valor;
    }

    public Long getId() {
        return id;
    }

    public String getIdentificacion() {
        return identificacion;
    }

    public String getNombre() {
        return nombre;
    }

    public Genero getGenero() {
        return genero;
    }

    public Integer getEdad() {
        return edad;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getTelefono() {
        return telefono;
    }
}
