package com.example.producer.controller;

import com.example.producer.model.PaymentPublishRequest;
import com.example.producer.model.PublishResponse;
import com.example.producer.service.EventPublisherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/producer")
@Tag(name = "PaymentProducer", description = "Publishes payment events onto the payment.events cluster address, consumed by PaymentReceiverVerticle")
public class PaymentController {

    private final EventPublisherService publisherService;

    public PaymentController(EventPublisherService publisherService) {
        this.publisherService = publisherService;
    }

    @Operation(summary = "Publish a payment event",
            description = "Forwards the payment through the clustered Vert.x event bus to whichever " +
                    "receiver-service node is running PaymentReceiverVerticle, which persists it into the `payments` table.")
    @ApiResponse(responseCode = "202", description = "Payment event accepted and forwarded")
    @PostMapping("/payments")
    public ResponseEntity<PublishResponse> publish(@Valid @RequestBody PaymentPublishRequest request) {
        PublishResponse response = publisherService.publishPayment(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
