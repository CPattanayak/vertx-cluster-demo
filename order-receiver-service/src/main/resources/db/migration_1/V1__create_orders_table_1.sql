CREATE TABLE IF NOT EXISTS orders (
    id                 VARCHAR(36) PRIMARY KEY,
    order_id           VARCHAR(64),
    customer_id        VARCHAR(64),
    payload            TEXT,
    status             VARCHAR(32) NOT NULL DEFAULT 'RECEIVED',
    source             VARCHAR(128),
    created_at         TIMESTAMP NOT NULL,
    received_at        TIMESTAMP NOT NULL,
    processed_by_node  VARCHAR(128)
);

CREATE INDEX IF NOT EXISTS idx_orders_created_at ON orders (created_at);
CREATE INDEX IF NOT EXISTS idx_orders_order_id ON orders (order_id);
CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON orders (customer_id);
