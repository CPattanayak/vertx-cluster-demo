package com.example.orderreceiver.model;

import java.time.OffsetDateTime;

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
