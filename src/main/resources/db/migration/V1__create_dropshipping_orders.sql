CREATE TABLE IF NOT EXISTS dropshipping_orders (
    id                    UUID         NOT NULL DEFAULT gen_random_uuid(),
    product_code          VARCHAR(100) NOT NULL,
    product_description   TEXT         NOT NULL,
    quantity              INTEGER      NOT NULL CHECK (quantity > 0),
    delivery_street       VARCHAR(255) NOT NULL,
    delivery_city         VARCHAR(100) NOT NULL,
    delivery_region       VARCHAR(100) NOT NULL,
    delivery_postal_code  VARCHAR(20)  NOT NULL,
    delivery_country      VARCHAR(10)  NOT NULL,
    customer_name         VARCHAR(200) NOT NULL,
    customer_phone        VARCHAR(30)  NOT NULL,
    customer_email        VARCHAR(200),
    expected_dispatch_date DATE        NOT NULL,
    special_conditions    TEXT,
    status                VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                              CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    assigned_provider_id  UUID         NOT NULL,
    estimated_dispatch_date DATE,
    rejection_reason      TEXT,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_dropshipping_orders PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_orders_provider_status
    ON dropshipping_orders (assigned_provider_id, status);
