package com.example.receiver.service;

import com.example.receiver.model.OrderRecord;
import com.example.receiver.repository.OrderRepository;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Non-blocking persistence service for order events, mirroring EventPersistenceService.
 */
@Service
public class OrderPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(OrderPersistenceService.class);

    private final OrderRepository repository;

    public OrderPersistenceService(OrderRepository repository) {
        this.repository = repository;
    }

    public Future<Void> persist(JsonObject body, String processedByNode) {
        OrderRecord record = new OrderRecord(
                body.getString("id", UUID.randomUUID().toString()),
                body.getString("orderId"),
                body.getString("customerId"),
                body.getString("payload"),
                body.getString("status", "RECEIVED"),
                body.getString("source"),
                body.getString("createdAt") != null
                        ? OffsetDateTime.parse(body.getString("createdAt"))
                        : OffsetDateTime.now(),
                OffsetDateTime.now(),
                processedByNode
        );

        return repository.save(record)
                .onSuccess(v -> log.info("Persisted order id={} orderId={} into PostgreSQL (node={})",
                        record.id(), record.orderId(), processedByNode))
                .onFailure(err -> log.error("Failed to persist order id={}", record.id(), err));
    }
}
