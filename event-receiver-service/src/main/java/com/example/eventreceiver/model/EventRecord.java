package com.example.eventreceiver.model;

import java.time.OffsetDateTime;

public record EventRecord(
        String id,
        String payload,
        String source,
        OffsetDateTime createdAt,
        OffsetDateTime receivedAt,
        String processedByNode
) {
}
