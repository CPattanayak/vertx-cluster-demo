package com.example.producer.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI producerOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Producer Service API")
                .description("REST facade over a clustered Vert.x event bus (Hazelcast cluster manager). " +
                        "Publishes messages consumed by receiver-service which persists them into PostgreSQL.")
                .version("v1.0")
                .contact(new Contact().name("Platform Team")));
    }
}
