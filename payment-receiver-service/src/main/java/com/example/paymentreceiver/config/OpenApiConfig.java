package com.example.paymentreceiver.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI paymentreceiverOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("PaymentReceiver Service API")
                .description("Consumes its domain's events from the clustered Vert.x event bus " +
                        "(Hazelcast cluster manager) and persists them into the shared PostgreSQL database.")
                .version("v1.0"));
    }
}
