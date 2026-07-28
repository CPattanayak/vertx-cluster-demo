package com.example.paymentreceiver.controller;

import com.example.paymentreceiver.model.PaymentRecord;
import com.example.paymentreceiver.repository.PaymentRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/v1/receiver")
@Tag(name = "PaymentReceiver", description = "Read access to payment events persisted into PostgreSQL")
public class PaymentQueryController {

    private final PaymentRepository repository;

    public PaymentQueryController(PaymentRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "List persisted payments")
    @GetMapping("/payments")
    public ResponseEntity<List<PaymentRecord>> list() throws ExecutionException, InterruptedException {
        List<PaymentRecord> payments = repository.findAll().toCompletionStage().toCompletableFuture().get();
        return ResponseEntity.ok(payments);
    }

    @Operation(summary = "Get a single persisted payment by id")
    @GetMapping("/payments/{id}")
    public ResponseEntity<PaymentRecord> get(@PathVariable String id) throws ExecutionException, InterruptedException {
        PaymentRecord payment = repository.findById(id).toCompletionStage().toCompletableFuture().get();
        return payment != null ? ResponseEntity.ok(payment) : ResponseEntity.notFound().build();
    }

    @Operation(summary = "Health of the payment-receiver node")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("UP");
    }
}
