package com.example.receiver.model;

import java.time.OffsetDateTime;

/**
 * Plain immutable record representing a persisted event row.
 * No JPA/Hibernate annotations needed — mapping to/from the `events` table is done
 * explicitly in EventRepository via Vert.x's RowMapper (see repository package).
 */
public record EventRecord(
        String id,
        String payload,
        String source,
        OffsetDateTime createdAt,
        OffsetDateTime receivedAt,
        String processedByNode
) {
}
