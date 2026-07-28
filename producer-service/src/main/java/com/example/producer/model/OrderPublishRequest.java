package com.example.producer.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Order event payload, forwarded onto the order.events cluster address and picked up by OrderReceiverVerticle")
public class OrderPublishRequest {

    @NotBlank
    @Schema(description = "Business order identifier", example = "ORD-10293")
    private String orderId;

    @Schema(description = "Customer identifier placing the order", example = "CUST-4471")
    private String customerId;

    @Schema(description = "Arbitrary order payload (e.g. JSON line items)", example = "{\"items\":[{\"sku\":\"ABC123\",\"qty\":2}]}")
    private String payload;

    @Schema(description = "Order status", example = "CREATED")
    private String status = "CREATED";

    @Schema(description = "Logical source/tag for the message", example = "checkout-service")
    private String source = "rest-api";

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
