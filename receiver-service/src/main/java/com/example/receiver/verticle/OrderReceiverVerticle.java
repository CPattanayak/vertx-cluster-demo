package com.example.receiver.verticle;

import com.example.receiver.config.SpringContextHolder;
import com.example.receiver.service.OrderPersistenceService;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vert.x verticle dedicated to the "order" domain. Listens on its own event-bus address
 * (default "order.events", configurable via app.vertx.order.event-bus-address) and
 * persists into the `orders` table via OrderPersistenceService.
 *
 * Runs alongside the generic ReceiverVerticle and PaymentReceiverVerticle in the same
 * receiver-service process, each independently configurable (worker pool size, address).
 */
public class OrderReceiverVerticle extends AbstractVerticle {

    private static final Logger log = LoggerFactory.getLogger(OrderReceiverVerticle.class);

    private final String eventBusAddress;
    private OrderPersistenceService persistenceService;

    public OrderReceiverVerticle(String eventBusAddress) {
        this.eventBusAddress = eventBusAddress;
    }

    public OrderReceiverVerticle() {
        this("order.events");
    }

    @Override
    public void start(Promise<Void> startPromise) {
        try {
            this.persistenceService = SpringContextHolder.getBean(OrderPersistenceService.class);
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
                        log.error("Failed to persist order id={}", body.getString("id"), err);
                        message.fail(500, "Order persistence failed: " + err.getMessage());
                    });
        });

        log.info("OrderReceiverVerticle listening on address='{}' (non-blocking, thread={})",
                eventBusAddress, Thread.currentThread().getName());
        startPromise.complete();
    }
}
