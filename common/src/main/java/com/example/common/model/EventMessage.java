package com.example.common.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Shared payload sent from the Producer (over the Vert.x cluster event bus)
 * to the Receiver, which persists it into PostgreSQL.
 */
public class EventMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String payload;
    private String source;
    private Instant createdAt;

    public EventMessage() {
    }

    public EventMessage(String payload, String source) {
        this.id = UUID.randomUUID().toString();
        this.payload = payload;
        this.source = source;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "EventMessage{" +
                "id='" + id + '\'' +
                ", payload='" + payload + '\'' +
                ", source='" + source + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
