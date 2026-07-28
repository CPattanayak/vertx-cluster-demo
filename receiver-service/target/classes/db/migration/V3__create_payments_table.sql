CREATE TABLE IF NOT EXISTS payments (
    id                 VARCHAR(36) PRIMARY KEY,
    order_id           VARCHAR(64),
    amount             NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency           VARCHAR(8) NOT NULL DEFAULT 'USD',
    status             VARCHAR(32) NOT NULL DEFAULT 'RECEIVED',
    source             VARCHAR(128),
    created_at         TIMESTAMP NOT NULL,
    received_at        TIMESTAMP NOT NULL,
    processed_by_node  VARCHAR(128)
);

CREATE INDEX IF NOT EXISTS idx_payments_created_at ON payments (created_at);
CREATE INDEX IF NOT EXISTS idx_payments_order_id ON payments (order_id);
