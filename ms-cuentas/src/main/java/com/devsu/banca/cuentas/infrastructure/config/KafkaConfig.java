package com.devsu.banca.cuentas.infrastructure.config;

import com.devsu.banca.cuentas.infrastructure.adapter.in.messaging.MensajeInvalidoException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

@Configuration
public class KafkaConfig {

    static final String SUFIJO_DLT = ".DLT";

    @Bean
    public NewTopic topicoClientes(@Value("${app.kafka.topico-clientes}") String nombre,
                                   @Value("${app.kafka.particiones:3}") int particiones,
                                   @Value("${app.kafka.replicas:1}") short replicas) {
        return TopicBuilder.name(nombre).partitions(particiones).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicoClientesDlt(@Value("${app.kafka.topico-clientes}") String nombre,
                                      @Value("${app.kafka.particiones:3}") int particiones,
                                      @Value("${app.kafka.replicas:1}") short replicas) {
        return TopicBuilder.name(nombre + SUFIJO_DLT).partitions(particiones).replicas(replicas).build();
    }

    @Bean
    public DefaultErrorHandler manejadorErroresKafka(KafkaTemplate<?, ?> kafkaTemplate) {
        DeadLetterPublishingRecoverer alDlt = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (registro, error) -> new TopicPartition(registro.topic() + SUFIJO_DLT, registro.partition()));
        ExponentialBackOff espera = new ExponentialBackOff(1_000, 2.0);
        espera.setMaxElapsedTime(60_000);
        DefaultErrorHandler manejador = new DefaultErrorHandler(alDlt, espera);
        manejador.addNotRetryableExceptions(MensajeInvalidoException.class);
        return manejador;
    }
}
