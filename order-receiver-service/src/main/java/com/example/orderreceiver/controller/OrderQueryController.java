package com.example.orderreceiver.controller;

import com.example.orderreceiver.model.OrderRecord;
import com.example.orderreceiver.repository.OrderRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/v1/receiver")
@Tag(name = "OrderReceiver", description = "Read access to order events persisted into PostgreSQL")
public class OrderQueryController {

    private final OrderRepository repository;

    public OrderQueryController(OrderRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "List persisted orders")
    @GetMapping("/orders")
    public ResponseEntity<List<OrderRecord>> list() throws ExecutionException, InterruptedException {
        List<OrderRecord> orders = repository.findAll().toCompletionStage().toCompletableFuture().get();
        return ResponseEntity.ok(orders);
    }

    @Operation(summary = "Get a single persisted order by id")
    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderRecord> get(@PathVariable String id) throws ExecutionException, InterruptedException {
        OrderRecord order = repository.findById(id).toCompletionStage().toCompletableFuture().get();
        return order != null ? ResponseEntity.ok(order) : ResponseEntity.notFound().build();
    }

    @Operation(summary = "Health of the order-receiver node")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("UP");
    }
}
