package com.devsu.banca.clientes.infrastructure.adapter.out.messaging;

import com.devsu.banca.clientes.application.event.ClienteEvento;
import com.devsu.banca.clientes.application.port.out.ClienteEventosPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class KafkaClienteEventosAdapter implements ClienteEventosPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaClienteEventosAdapter.class);

    private final ApplicationEventPublisher publicador;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topico;

    public KafkaClienteEventosAdapter(ApplicationEventPublisher publicador,
                                      KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper,
                                      @Value("${app.kafka.topico-clientes}") String topico) {
        this.publicador = publicador;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topico = topico;
    }

    @Override
    public void publicar(ClienteEvento evento) {
        publicador.publishEvent(evento);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviar(ClienteEvento evento) {
        try {
            kafkaTemplate.send(topico, evento.clienteId(), objectMapper.writeValueAsString(evento))
                    .whenComplete((resultado, error) -> {
                        if (error != null) {
                            registrarFallo(evento, error);
                        } else {
                            log.info("Evento {} publicado clienteId={}", evento.tipo(), evento.clienteId());
                        }
                    });
        } catch (JsonProcessingException | RuntimeException e) {
            registrarFallo(evento, e);
        }
    }

    private static void registrarFallo(ClienteEvento evento, Throwable error) {
        log.error("No se pudo publicar el evento {} clienteId={}: {}",
                evento.tipo(), evento.clienteId(), error.getMessage());
    }
}
