package com.example.producer.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Payload accepted by the producer REST endpoint and forwarded onto the Vert.x event bus")
public class PublishRequest {

    @NotBlank
    @Schema(description = "Arbitrary text/JSON payload to persist", example = "hello from producer")
    private String payload;

    @Schema(description = "Logical source/tag for the message", example = "rest-api")
    private String source = "rest-api";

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
}
