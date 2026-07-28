package com.example.producer.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Payment event payload, forwarded onto the payment.events cluster address and picked up by PaymentReceiverVerticle")
public class PaymentPublishRequest {

    @NotBlank
    @Schema(description = "Business order identifier this payment is for", example = "ORD-10293")
    private String orderId;

    @NotNull
    @Schema(description = "Payment amount", example = "49.99")
    private BigDecimal amount;

    @Schema(description = "ISO currency code", example = "USD")
    private String currency = "USD";

    @Schema(description = "Payment status", example = "AUTHORIZED")
    private String status = "AUTHORIZED";

    @Schema(description = "Logical source/tag for the message", example = "payment-gateway")
    private String source = "rest-api";

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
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
