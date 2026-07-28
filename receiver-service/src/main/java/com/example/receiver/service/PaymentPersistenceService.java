package com.example.receiver.service;

import com.example.receiver.model.PaymentRecord;
import com.example.receiver.repository.PaymentRepository;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Non-blocking persistence service for payment events, mirroring EventPersistenceService.
 */
@Service
public class PaymentPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(PaymentPersistenceService.class);

    private final PaymentRepository repository;

    public PaymentPersistenceService(PaymentRepository repository) {
        this.repository = repository;
    }

    public Future<Void> persist(JsonObject body, String processedByNode) {
        PaymentRecord record = new PaymentRecord(
                body.getString("id", UUID.randomUUID().toString()),
                body.getString("orderId"),
                body.getValue("amount") != null ? new BigDecimal(body.getValue("amount").toString()) : BigDecimal.ZERO,
                body.getString("currency", "USD"),
                body.getString("status", "RECEIVED"),
                body.getString("source"),
                body.getString("createdAt") != null
                        ? OffsetDateTime.parse(body.getString("createdAt"))
                        : OffsetDateTime.now(),
                OffsetDateTime.now(),
                processedByNode
        );

        return repository.save(record)
                .onSuccess(v -> log.info("Persisted payment id={} orderId={} amount={} into PostgreSQL (node={})",
                        record.id(), record.orderId(), record.amount(), processedByNode))
                .onFailure(err -> log.error("Failed to persist payment id={}", record.id(), err));
    }
}
