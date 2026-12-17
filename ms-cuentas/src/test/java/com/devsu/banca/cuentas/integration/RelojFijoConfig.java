package com.devsu.banca.cuentas.integration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

@TestConfiguration
public class RelojFijoConfig {

    public static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    @Bean
    @Primary
    public Clock relojFijo() {
        return Clock.fixed(LocalDateTime.of(2022, 2, 10, 10, 0).atZone(ZONA).toInstant(), ZONA);
    }
}
