package com.example.producer.controller;

import com.example.producer.model.PublishRequest;
import com.example.producer.model.PublishResponse;
import com.example.producer.service.EventPublisherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/producer")
@Tag(name = "Producer", description = "Publishes events onto the clustered Vert.x event bus")
public class ProducerController {

    private final EventPublisherService publisherService;

    public ProducerController(EventPublisherService publisherService) {
        this.publisherService = publisherService;
    }

    @Operation(summary = "Publish a message",
            description = "Accepts a payload over REST and forwards it through the clustered " +
                    "Vert.x event bus (Hazelcast-backed) to the receiver-service, which persists it into PostgreSQL.")
    @ApiResponse(responseCode = "202", description = "Message accepted and forwarded")
    @PostMapping("/events")
    public ResponseEntity<PublishResponse> publish(@Valid @RequestBody PublishRequest request) {
        PublishResponse response = publisherService.publish(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @Operation(summary = "Health of the producer node")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("UP");
    }
}
