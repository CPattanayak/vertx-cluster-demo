package com.example.producer.service;

import com.example.producer.config.VertxProperties;
import com.example.producer.model.OrderPublishRequest;
import com.example.producer.model.PaymentPublishRequest;
import com.example.producer.model.PublishRequest;
import com.example.producer.model.PublishResponse;
import com.example.producer.verticle.ProducerVerticle;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Publishes messages onto the local dispatch address, which ProducerVerticle then
 * forwards onto whichever cluster-wide event-bus address is set as "targetAddress" —
 * this is what lets a single producer route to multiple independent receivers
 * (generic / order / payment / ...) just by choosing a different target address per
 * domain, without needing separate producer verticles.
 */
@Service
public class EventPublisherService {

    private final Vertx vertx;
    private final VertxProperties properties;

    public EventPublisherService(Vertx vertx, VertxProperties properties) {
        this.vertx = vertx;
        this.properties = properties;
    }

    /** Generic/default publish — routed to app.vertx.event-bus-address (OrderReceiverVerticle's sibling: the generic ReceiverVerticle). */
    public PublishResponse publish(PublishRequest request) {
        String id = UUID.randomUUID().toString();

        JsonObject body = new JsonObject()
                .put("id", id)
                .put("payload", request.getPayload())
                .put("source", request.getSource())
                .put("createdAt", Instant.now().toString())
                .put("targetAddress", properties.getEventBusAddress());

        return dispatch(id, body);
    }

    /** Publishes an order event — routed to app.vertx.order-event-bus-address (OrderReceiverVerticle). */
    public PublishResponse publishOrder(OrderPublishRequest request) {
        String id = UUID.randomUUID().toString();

        JsonObject body = new JsonObject()
                .put("id", id)
                .put("orderId", request.getOrderId())
                .put("customerId", request.getCustomerId())
                .put("payload", request.getPayload())
                .put("status", request.getStatus())
                .put("source", request.getSource())
                .put("createdAt", Instant.now().toString())
                .put("targetAddress", properties.getOrderEventBusAddress());

        return dispatch(id, body);
    }

    /** Publishes a payment event — routed to app.vertx.payment-event-bus-address (PaymentReceiverVerticle). */
    public PublishResponse publishPayment(PaymentPublishRequest request) {
        String id = UUID.randomUUID().toString();

        JsonObject body = new JsonObject()
                .put("id", id)
                .put("orderId", request.getOrderId())
                .put("amount", request.getAmount())
                .put("currency", request.getCurrency())
                .put("status", request.getStatus())
                .put("source", request.getSource())
                .put("createdAt", Instant.now().toString())
                .put("targetAddress", properties.getPaymentEventBusAddress());

        return dispatch(id, body);
    }

    private PublishResponse dispatch(String id, JsonObject body) {
        CompletableFuture<PublishResponse> future = new CompletableFuture<>();

        vertx.eventBus().<JsonObject>request(ProducerVerticle.LOCAL_DISPATCH_ADDRESS, body, reply -> {
            if (reply.succeeded()) {
                JsonObject result = reply.result().body();
                future.complete(new PublishResponse(id, "ACCEPTED", String.valueOf(result.getValue("detail"))));
            } else {
                future.completeExceptionally(reply.cause());
            }
        });

        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            return new PublishResponse(id, "ERROR", e.getMessage());
        }
    }
}
