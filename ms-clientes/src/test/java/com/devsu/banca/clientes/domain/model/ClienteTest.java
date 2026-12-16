package com.devsu.banca.clientes.domain.model;

import com.devsu.banca.clientes.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Entidad de dominio Cliente")
class ClienteTest {

    private static final String HASH = "$2a$10$hashDePrueba";

    private static DatosPersona datosJoseLema() {
        return new DatosPersona("Jose Lema", Genero.MASCULINO, 35, "1712345678",
                "Otavalo sn y principal", "098254785");
    }

    @Test
    @DisplayName("un cliente nuevo queda activo, con clienteId generado y hereda los datos de Persona")
    void nuevoClienteQuedaActivo() {
        Cliente cliente = Cliente.nuevo(datosJoseLema(), HASH);

        assertThat(cliente).isInstanceOf(Persona.class);
        assertThat(cliente.getClienteId()).isNotBlank();
        assertThat(cliente.isEstado()).isTrue();
        assertThat(cliente.isEliminado()).isFalse();
        assertThat(cliente.getNombre()).isEqualTo("Jose Lema");
        assertThat(cliente.getIdentificacion()).isEqualTo("1712345678");
        assertThat(cliente.getContrasena()).isEqualTo(HASH);
    }

    @Test
    @DisplayName("cada cliente nuevo recibe un clienteId distinto")
    void clienteIdUnico() {
        assertThat(Cliente.nuevo(datosJoseLema(), HASH).getClienteId())
                .isNotEqualTo(Cliente.nuevo(datosJoseLema(), HASH).getClienteId());
    }

    @Test
    @DisplayName("normaliza los espacios del nombre")
    void normalizaNombre() {
        DatosPersona datos = new DatosPersona("  Jose    Lema ", Genero.MASCULINO, 35, "1712345678",
                "Otavalo sn y principal", "098254785");

        assertThat(Cliente.nuevo(datos, HASH).getNombre()).isEqualTo("Jose Lema");
    }

    @ParameterizedTest(name = "edad {0}")
    @ValueSource(ints = {0, 17, 121})
    @DisplayName("rechaza edades fuera del rango permitido para un titular")
    void rechazaEdadInvalida(int edad) {
        DatosPersona datos = new DatosPersona("Jose Lema", Genero.MASCULINO, edad, "1712345678",
                "Otavalo sn y principal", "098254785");

        assertThatThrownBy(() -> Cliente.nuevo(datos, HASH))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("mayor de edad");
    }

    @Test
    @DisplayName("rechaza un teléfono con formato inválido")
    void rechazaTelefonoInvalido() {
        DatosPersona datos = new DatosPersona("Jose Lema", Genero.MASCULINO, 35, "1712345678",
                "Otavalo sn y principal", "09-82");

        assertThatThrownBy(() -> Cliente.nuevo(datos, HASH))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("teléfono");
    }

    @Test
    @DisplayName("exige la contraseña cifrada")
    void exigeContrasena() {
        assertThatThrownBy(() -> Cliente.nuevo(datosJoseLema(), " "))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("La contraseña es obligatoria");
    }

    @Test
    @DisplayName("actualiza los datos personales pero no permite cambiar la identificación")
    void identificacionInmutable() {
        Cliente cliente = Cliente.nuevo(datosJoseLema(), HASH);

        cliente.actualizarDatos(new DatosPersona("Jose Lema", Genero.MASCULINO, 36, "1712345678",
                "Av. Amazonas", "098254785"));
        assertThat(cliente.getDireccion()).isEqualTo("Av. Amazonas");
        assertThat(cliente.getEdad()).isEqualTo(36);

        assertThatThrownBy(() -> cliente.actualizarDatos(new DatosPersona("Jose Lema", Genero.MASCULINO, 36,
                "9999999999", "Av. Amazonas", "098254785")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("La identificación de una persona no puede modificarse");
    }

    @Test
    @DisplayName("se puede desactivar y volver a activar")
    void desactivarYActivar() {
        Cliente cliente = Cliente.nuevo(datosJoseLema(), HASH);

        cliente.desactivar();
        assertThat(cliente.isEstado()).isFalse();

        cliente.activar();
        assertThat(cliente.isEstado()).isTrue();
    }

    @Test
    @DisplayName("la eliminación es lógica y bloquea cambios posteriores")
    void eliminacionLogica() {
        Cliente cliente = Cliente.nuevo(datosJoseLema(), HASH);

        cliente.eliminar();

        assertThat(cliente.isEliminado()).isTrue();
        assertThat(cliente.isEstado()).isFalse();
        assertThatThrownBy(cliente::activar)
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El cliente fue eliminado y no admite cambios");
    }
}
