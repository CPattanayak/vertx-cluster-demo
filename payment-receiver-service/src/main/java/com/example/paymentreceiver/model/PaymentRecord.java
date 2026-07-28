package com.example.paymentreceiver.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentRecord(
        String id,
        String orderId,
        BigDecimal amount,
        String currency,
        String status,
        String source,
        OffsetDateTime createdAt,
        OffsetDateTime receivedAt,
        String processedByNode
) {
}
