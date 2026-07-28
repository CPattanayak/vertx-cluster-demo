package com.example.eventreceiver.controller;

import com.example.eventreceiver.model.EventRecord;
import com.example.eventreceiver.repository.EventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/v1/receiver")
@Tag(name = "EventReceiver", description = "Read access to generic events persisted into PostgreSQL")
public class EventQueryController {

    private final EventRepository repository;

    public EventQueryController(EventRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "List persisted events")
    @GetMapping("/events")
    public ResponseEntity<List<EventRecord>> list() throws ExecutionException, InterruptedException {
        List<EventRecord> events = repository.findAll().toCompletionStage().toCompletableFuture().get();
        return ResponseEntity.ok(events);
    }

    @Operation(summary = "Get a single persisted event by id")
    @GetMapping("/events/{id}")
    public ResponseEntity<EventRecord> get(@PathVariable String id) throws ExecutionException, InterruptedException {
        EventRecord event = repository.findById(id).toCompletionStage().toCompletableFuture().get();
        return event != null ? ResponseEntity.ok(event) : ResponseEntity.notFound().build();
    }

    @Operation(summary = "Health of the event-receiver node")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("UP");
    }
}
