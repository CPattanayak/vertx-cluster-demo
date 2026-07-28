package com.example.receiver.model;

import java.time.OffsetDateTime;

/**
 * Plain immutable record representing a persisted order row (orders table).
 */
public record OrderRecord(
        String id,
        String orderId,
        String customerId,
        String payload,
        String status,
        String source,
        OffsetDateTime createdAt,
        OffsetDateTime receivedAt,
        String processedByNode
) {
}
