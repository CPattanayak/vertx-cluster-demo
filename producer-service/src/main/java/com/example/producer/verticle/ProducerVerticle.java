package com.example.producer.verticle;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vert.x worker verticle. It is deployed multiple times (see app.vertx.worker-instances)
 * to form a configurable worker pool. It listens on a local event-bus address that the
 * REST controller publishes to, then forwards onto the CLUSTER-WIDE address so that any
 * Receiver-service node in the Hazelcast cluster can pick it up and persist it to PostgreSQL.
 */
public class ProducerVerticle extends AbstractVerticle {

    private static final Logger log = LoggerFactory.getLogger(ProducerVerticle.class);

    public static final String LOCAL_DISPATCH_ADDRESS = "producer.local.dispatch";

    @Override
    public void start(Promise<Void> startPromise) {
        vertx.eventBus().<JsonObject>consumer(LOCAL_DISPATCH_ADDRESS, message -> {
            JsonObject body = message.body();
            String targetAddress = body.getString("targetAddress", "event.ingest");

            log.info("[{}] Forwarding message id={} to cluster address={}",
                    Thread.currentThread().getName(), body.getString("id"), targetAddress);

            vertx.eventBus().request(targetAddress, body, reply -> {
                if (reply.succeeded()) {
                    message.reply(new JsonObject().put("status", "ACK").put("detail", reply.result().body()));
                } else {
                    log.error("Receiver did not acknowledge message", reply.cause());
                    message.fail(500, "Receiver processing failed: " + reply.cause().getMessage());
                }
            });
        });

        log.info("ProducerVerticle deployed on thread {}", Thread.currentThread().getName());
        startPromise.complete();
    }
}
