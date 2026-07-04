CREATE TABLE IF NOT EXISTS order_audit_log (
    id               UUID        NOT NULL DEFAULT gen_random_uuid(),
    order_id         UUID        NOT NULL,
    previous_status  VARCHAR(20),
    new_status       VARCHAR(20) NOT NULL,
    actor_id         UUID        NOT NULL,
    actor_type       VARCHAR(50) NOT NULL DEFAULT 'PROVIDER',
    timestamp        TIMESTAMPTZ NOT NULL DEFAULT now(),
    metadata         JSONB,
    CONSTRAINT pk_order_audit_log PRIMARY KEY (id),
    CONSTRAINT fk_audit_order FOREIGN KEY (order_id)
        REFERENCES dropshipping_orders (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_audit_order_id ON order_audit_log (order_id);
