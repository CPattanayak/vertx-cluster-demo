package com.example.paymentreceiver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PaymentReceiverApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentReceiverApplication.class, args);
    }
}
