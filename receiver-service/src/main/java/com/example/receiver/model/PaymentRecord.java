package com.example.receiver.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Plain immutable record representing a persisted payment row (payments table).
 */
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
