package com.devsu.banca.clientes.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicosConfig {

    @Bean
    public NewTopic topicoClientes(@Value("${app.kafka.topico-clientes}") String nombre,
                                   @Value("${app.kafka.particiones:3}") int particiones,
                                   @Value("${app.kafka.replicas:1}") short replicas) {
        return TopicBuilder.name(nombre).partitions(particiones).replicas(replicas).build();
    }
}
