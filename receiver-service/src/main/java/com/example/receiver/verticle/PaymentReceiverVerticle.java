package com.example.receiver.verticle;

import com.example.receiver.config.SpringContextHolder;
import com.example.receiver.service.PaymentPersistenceService;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vert.x verticle dedicated to the "payment" domain. Listens on its own event-bus address
 * (default "payment.events", configurable via app.vertx.payment.event-bus-address) and
 * persists into the `payments` table via PaymentPersistenceService.
 *
 * Runs alongside the generic ReceiverVerticle and OrderReceiverVerticle in the same
 * receiver-service process, each independently configurable (worker pool size, address).
 */
public class PaymentReceiverVerticle extends AbstractVerticle {

    private static final Logger log = LoggerFactory.getLogger(PaymentReceiverVerticle.class);

    private final String eventBusAddress;
    private PaymentPersistenceService persistenceService;

    public PaymentReceiverVerticle(String eventBusAddress) {
        this.eventBusAddress = eventBusAddress;
    }

    public PaymentReceiverVerticle() {
        this("payment.events");
    }

    @Override
    public void start(Promise<Void> startPromise) {
        try {
            this.persistenceService = SpringContextHolder.getBean(PaymentPersistenceService.class);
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
                        log.error("Failed to persist payment id={}", body.getString("id"), err);
                        message.fail(500, "Payment persistence failed: " + err.getMessage());
                    });
        });

        log.info("PaymentReceiverVerticle listening on address='{}' (non-blocking, thread={})",
                eventBusAddress, Thread.currentThread().getName());
        startPromise.complete();
    }
}
