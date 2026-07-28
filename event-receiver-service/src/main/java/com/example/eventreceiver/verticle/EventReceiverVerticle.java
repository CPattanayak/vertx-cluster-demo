package com.example.eventreceiver.verticle;

import com.example.eventreceiver.config.SpringContextHolder;
import com.example.eventreceiver.service.EventPersistenceService;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventReceiverVerticle extends AbstractVerticle {

    private static final Logger log = LoggerFactory.getLogger(EventReceiverVerticle.class);

    private final String eventBusAddress;
    private EventPersistenceService persistenceService;

    public EventReceiverVerticle(String eventBusAddress) {
        this.eventBusAddress = eventBusAddress;
    }

    public EventReceiverVerticle() {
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

        log.info("EventReceiverVerticle listening on address='{}' (non-blocking, thread={})",
                eventBusAddress, Thread.currentThread().getName());
        startPromise.complete();
    }
}
