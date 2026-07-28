package com.example.orderreceiver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OrderReceiverApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderReceiverApplication.class, args);
    }
}
