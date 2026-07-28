package com.example.receiver.verticle;

import com.example.receiver.config.SpringContextHolder;
import com.example.receiver.service.EventPersistenceService;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vert.x verticle that is clustered (via Hazelcast) with the producer-service nodes.
 * It listens on the shared event-bus address (e.g. "event.ingest") and, whichever node
 * in the cluster is chosen to handle a given message, persists it into PostgreSQL using
 * the non-blocking Vert.x Reactive SQL Client (EventPersistenceService -> EventRepository).
 *
 * Because persistence is now fully non-blocking (no JDBC/Hibernate calls), this verticle
 * no longer needs to run on Vert.x's worker thread pool — it can run directly on the
 * event loop (see app.vertx.worker=false), which is more efficient for I/O-bound work.
 */
public class ReceiverVerticle extends AbstractVerticle {

    private static final Logger log = LoggerFactory.getLogger(ReceiverVerticle.class);

    private final String eventBusAddress;
    private EventPersistenceService persistenceService;

    public ReceiverVerticle(String eventBusAddress) {
        this.eventBusAddress = eventBusAddress;
    }

    // No-arg constructor kept for cases where Vert.x instantiates reflectively;
    // falls back to the default address.
    public ReceiverVerticle() {
        this("event.ingest");
    }

    @Override
    public void start(Promise<Void> startPromise) {
        try {
            this.persistenceService = SpringContextHolder.getBean(EventPersistenceService.class);
        } catch (Exception e) {
            startPromise.fail(e);
            return;
        }

        String nodeId = vertx.getOrCreateContext().deploymentID();

        vertx.eventBus().<JsonObject>consumer(eventBusAddress, message -> {
            JsonObject body = message.body();

            persistenceService.persist(body, nodeId)
                    .onSuccess(v -> message.reply(new JsonObject()
                            .put("status", "PERSISTED")
                            .put("id", body.getString("id"))))
                    .onFailure(err -> {
                        log.error("Failed to persist event id={}", body.getString("id"), err);
                        message.fail(500, "Persistence failed: " + err.getMessage());
                    });
        });

        log.info("ReceiverVerticle listening on address='{}' (non-blocking, thread={})",
                eventBusAddress, Thread.currentThread().getName());
        startPromise.complete();
    }
}
