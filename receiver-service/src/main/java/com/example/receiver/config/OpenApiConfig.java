package com.example.receiver.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI receiverOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Receiver Service API")
                .description("Consumes events from the clustered Vert.x event bus (Hazelcast cluster manager) " +
                        "and persists them into PostgreSQL.")
                .version("v1.0"));
    }
}
