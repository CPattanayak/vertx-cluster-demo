package com.example.receiver.service;

import com.example.receiver.model.EventRecord;
import com.example.receiver.repository.EventRepository;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

/**
 * Non-blocking persistence service. Returns a Vert.x Future rather than blocking the
 * calling thread, so it can be composed directly from the ReceiverVerticle's event-loop
 * event-bus handler without needing a worker thread pool.
 */
@Service
public class EventPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(EventPersistenceService.class);

    private final EventRepository repository;

    public EventPersistenceService(EventRepository repository) {
        this.repository = repository;
    }

    public Future<Void> persist(JsonObject body, String processedByNode) {
        EventRecord record = new EventRecord(
                body.getString("id"),
                body.getString("payload"),
                body.getString("source"),
                body.getString("createdAt") != null
                        ? OffsetDateTime.parse(body.getString("createdAt"))
                        : OffsetDateTime.now(),
                OffsetDateTime.now(),
                processedByNode
        );

        return repository.save(record)
                .onSuccess(v -> log.info("Persisted event id={} into PostgreSQL (node={})", record.id(), processedByNode))
                .onFailure(err -> log.error("Failed to persist event id={}", record.id(), err));
    }
}
