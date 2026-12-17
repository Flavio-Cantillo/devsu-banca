package com.devsu.banca.cuentas.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

@Configuration
public class AplicacionConfig {

    static final Duration PRECISION_BASE_DATOS = Duration.ofNanos(1_000);

    @Bean
    public Clock clock(@Value("${app.zona-horaria:America/Guayaquil}") String zona) {
        return Clock.tick(Clock.system(ZoneId.of(zona)), PRECISION_BASE_DATOS);
    }

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("ms-cuentas")
                .description("Cuentas, movimientos y estado de cuenta")
                .version("1.0.0"));
    }
}
