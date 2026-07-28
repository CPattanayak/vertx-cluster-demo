package com.example.receiver.controller;

import com.example.receiver.model.EventRecord;
import com.example.receiver.repository.EventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/v1/receiver")
@Tag(name = "Receiver", description = "Read access to events persisted from the Vert.x cluster into PostgreSQL")
public class EventQueryController {

    private final EventRepository repository;

    public EventQueryController(EventRepository repository) {
        this.repository = repository;
    }

    // Note: the underlying repository is fully non-blocking (Vert.x Future). Spring MVC's
    // servlet stack is still request/thread-per-call here, so we bridge the Future to a
    // blocking wait at this outermost boundary only. For an end-to-end non-blocking HTTP
    // stack, swap spring-boot-starter-web for spring-boot-starter-webflux and return
    // Mono/CompletionStage directly from these handlers instead.
    @Operation(summary = "List persisted events")
    @GetMapping("/events")
    public ResponseEntity<List<EventRecord>> list() throws ExecutionException, InterruptedException {
        List<EventRecord> events = repository.findAll()
                .toCompletionStage()
                .toCompletableFuture()
                .get();
        return ResponseEntity.ok(events);
    }

    @Operation(summary = "Get a single persisted event by id")
    @GetMapping("/events/{id}")
    public ResponseEntity<EventRecord> get(@PathVariable String id) throws ExecutionException, InterruptedException {
        EventRecord event = repository.findById(id)
                .toCompletionStage()
                .toCompletableFuture()
                .get();
        return event != null ? ResponseEntity.ok(event) : ResponseEntity.notFound().build();
    }

    @Operation(summary = "Health of the receiver node")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("UP");
    }
}
