package com.example.producer.service;

import com.example.producer.config.VertxProperties;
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

@Service
public class EventPublisherService {

    private final Vertx vertx;
    private final VertxProperties properties;

    public EventPublisherService(Vertx vertx, VertxProperties properties) {
        this.vertx = vertx;
        this.properties = properties;
    }

    public PublishResponse publish(PublishRequest request) {
        String id = UUID.randomUUID().toString();

        JsonObject body = new JsonObject()
                .put("id", id)
                .put("payload", request.getPayload())
                .put("source", request.getSource())
                .put("createdAt", Instant.now().toString())
                .put("targetAddress", properties.getEventBusAddress());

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
