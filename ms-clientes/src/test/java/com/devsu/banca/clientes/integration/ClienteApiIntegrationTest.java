package com.devsu.banca.clientes.integration;

import com.devsu.banca.clientes.application.event.ClienteEvento;
import com.devsu.banca.clientes.application.event.TipoEventoCliente;
import com.devsu.banca.clientes.application.port.out.ClienteEventosPort;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClienteApiIntegrationTest {

    private static final String TOPICO = "clientes.eventos";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClienteEventosPort eventos;

    @Autowired
    private TransactionTemplate transaccion;

    @MockitoBean
    private KafkaTemplate<String, String> kafka;

    @BeforeEach
    void kafkaConfirmaLosEnvios() {
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private static String cliente(String nombre, String identificacion) {
        return """
                {"nombre":"%s","genero":"masculino","edad":35,"identificacion":"%s",
                 "direccion":"Otavalo sn y principal","telefono":"098254785","contrasena":"1234","estado":true}
                """.formatted(nombre, identificacion);
    }

    @Test
    void cicloDeVidaCompletoDelClientePublicaUnEventoPorCambio() throws Exception {
        String respuesta = mvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cliente("Jose Lema", "1712345678")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.clienteId").isNotEmpty())
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String clienteId = JsonPath.read(respuesta, "$.clienteId");

        mvc.perform(get("/api/clientes/{id}", clienteId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Jose Lema"))
                .andExpect(jsonPath("$.genero").value("MASCULINO"))
                .andExpect(jsonPath("$.contrasena").doesNotExist());

        mvc.perform(patch("/api/clientes/{id}", clienteId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direccion\":\"Av. Amazonas\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Av. Amazonas"))
                .andExpect(jsonPath("$.nombre").value("Jose Lema"));

        mvc.perform(put("/api/clientes/{id}", clienteId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Jose Lema","genero":"MASCULINO","edad":36,"direccion":"Otavalo",
                                 "telefono":"098254785","estado":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.edad").value(36))
                .andExpect(jsonPath("$.estado").value(false));

        mvc.perform(delete("/api/clientes/{id}", clienteId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/clientes/{id}", clienteId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(startsWith("No existe un cliente con clienteId " + clienteId)));

        ArgumentCaptor<String> mensajes = ArgumentCaptor.forClass(String.class);
        verify(kafka, times(4)).send(eq(TOPICO), eq(clienteId), mensajes.capture());
        List<String> tipos = mensajes.getAllValues().stream().map(m -> JsonPath.<String>read(m, "$.tipo")).toList();
        assertThat(tipos).containsExactly("CLIENTE_CREADO", "CLIENTE_ACTUALIZADO", "CLIENTE_ACTUALIZADO",
                "CLIENTE_ELIMINADO");
        assertThat(mensajes.getAllValues()).noneMatch(m -> m.contains("contrasena") || m.contains("1234\""));
    }

    @Test
    void datosRechazadosNoGuardanNiPublicanNada() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content(cliente("Juan Osorio", "1755555555")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content(cliente("Juan Osorio", "1755555555")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Ya existe una persona registrada con la identificación 1755555555"));

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"edad\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.edad").value("debe ser mayor que o igual a 18"))
                .andExpect(jsonPath("$.errores.identificacion").exists());

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content(cliente("Ana Ruiz", "1766666666").replace("\"1234\"", "\"" + "ñ".repeat(40) + "\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(startsWith("La contraseña es demasiado larga")));

        mvc.perform(get("/api/clientes").param("tamano", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.tamano").value("debe ser mayor que o igual a 1"));

        verify(kafka, times(1)).send(eq(TOPICO), anyString(), contains("CLIENTE_CREADO"));
    }

    @Test
    void elEventoSoloSePublicaCuandoLaTransaccionSeConfirma() {
        ClienteEvento evento = new ClienteEvento(TipoEventoCliente.CLIENTE_ACTUALIZADO, "cliente-prueba",
                "Cliente Prueba", "1700000000", true, Instant.now());

        transaccion.executeWithoutResult(estado -> {
            eventos.publicar(evento);
            estado.setRollbackOnly();
        });
        verify(kafka, never()).send(anyString(), anyString(), anyString());

        transaccion.executeWithoutResult(estado -> {
            eventos.publicar(evento);
            verify(kafka, never()).send(anyString(), anyString(), anyString());
        });
        verify(kafka).send(eq(TOPICO), eq("cliente-prueba"), contains("CLIENTE_ACTUALIZADO"));
    }
}
