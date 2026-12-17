package com.devsu.banca.cuentas.infrastructure.adapter.in.messaging;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ClienteEventosListenerTest {

    private final SincronizarClienteUseCase sincronizar = mock(SincronizarClienteUseCase.class);
    private final ClienteEventosListener listener =
            new ClienteEventosListener(sincronizar, new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void unEventoValidoSeAplicaEnLaReplica() {
        listener.recibir("""
                {"tipo":"CLIENTE_ACTUALIZADO","clienteId":"c-1","nombre":"Jose Lema","identificacion":"1712345678",
                 "estado":false,"ocurridoEn":"2022-02-10T15:00:00Z","campoNuevo":"se ignora"}
                """);

        ArgumentCaptor<ClienteEvento> evento = ArgumentCaptor.forClass(ClienteEvento.class);
        verify(sincronizar).aplicar(evento.capture());
        assertThat(evento.getValue().clienteId()).isEqualTo("c-1");
        assertThat(evento.getValue().nombre()).isEqualTo("Jose Lema");
        assertThat(evento.getValue().estado()).isFalse();
        assertThat(evento.getValue().ocurridoEn()).isEqualTo(Instant.parse("2022-02-10T15:00:00Z"));
    }

    @Test
    void unJsonInvalidoLanzaMensajeInvalidoParaIrAlDlt() {
        assertThatThrownBy(() -> listener.recibir("esto no es JSON"))
                .isInstanceOf(MensajeInvalidoException.class)
                .hasMessageStartingWith("Mensaje de cliente inválido");
        verifyNoInteractions(sincronizar);
    }
}
