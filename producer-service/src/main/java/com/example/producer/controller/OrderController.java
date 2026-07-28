package com.example.producer.controller;

import com.example.producer.model.OrderPublishRequest;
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
@Tag(name = "OrderProducer", description = "Publishes order events onto the order.events cluster address, consumed by OrderReceiverVerticle")
public class OrderController {

    private final EventPublisherService publisherService;

    public OrderController(EventPublisherService publisherService) {
        this.publisherService = publisherService;
    }

    @Operation(summary = "Publish an order event",
            description = "Forwards the order through the clustered Vert.x event bus to whichever " +
                    "receiver-service node is running OrderReceiverVerticle, which persists it into the `orders` table.")
    @ApiResponse(responseCode = "202", description = "Order event accepted and forwarded")
    @PostMapping("/orders")
    public ResponseEntity<PublishResponse> publish(@Valid @RequestBody OrderPublishRequest request) {
        PublishResponse response = publisherService.publishOrder(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
