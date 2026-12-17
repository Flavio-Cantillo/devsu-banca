package com.devsu.banca.cuentas.infrastructure.adapter.in.messaging;

import com.devsu.banca.cuentas.application.event.ClienteEvento;
import com.devsu.banca.cuentas.application.port.in.SincronizarClienteUseCase;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ClienteEventosListener {

    private final SincronizarClienteUseCase sincronizar;
    private final ObjectMapper objectMapper;

    public ClienteEventosListener(SincronizarClienteUseCase sincronizar, ObjectMapper objectMapper) {
        this.sincronizar = sincronizar;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(id = "clientes-eventos", topics = "${app.kafka.topico-clientes}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void recibir(String mensaje) {
        ClienteEvento evento;
        try {
            evento = objectMapper.readValue(mensaje, ClienteEvento.class);
        } catch (JsonProcessingException e) {
            throw new MensajeInvalidoException("Mensaje de cliente inválido: " + e.getOriginalMessage(), e);
        }
        sincronizar.aplicar(evento);
    }
}
