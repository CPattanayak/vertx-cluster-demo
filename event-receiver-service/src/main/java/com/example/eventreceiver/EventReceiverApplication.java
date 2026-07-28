package com.example.eventreceiver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EventReceiverApplication {
    public static void main(String[] args) {
        SpringApplication.run(EventReceiverApplication.class, args);
    }
}
