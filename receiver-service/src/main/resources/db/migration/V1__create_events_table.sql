CREATE TABLE IF NOT EXISTS events (
    id                 VARCHAR(36) PRIMARY KEY,
    payload            TEXT NOT NULL,
    source             VARCHAR(128),
    created_at         TIMESTAMP NOT NULL,
    received_at        TIMESTAMP NOT NULL,
    processed_by_node  VARCHAR(128)
);

CREATE INDEX IF NOT EXISTS idx_events_created_at ON events (created_at);
CREATE INDEX IF NOT EXISTS idx_events_source ON events (source);
