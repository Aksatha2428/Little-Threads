-- ============================================================================
-- Little-Threads: Orders, Custom Orders (RFQ), Tracking & SKU Inventory
-- Flyway V2 Schema Extension (PostgreSQL 16+)
-- ============================================================================

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS shipping_address TEXT,
    ADD COLUMN IF NOT EXISTS notes            TEXT,
    ADD COLUMN IF NOT EXISTS rfq_id           BIGINT;

CREATE TABLE rfq_requests (
    rfq_id                  BIGSERIAL                PRIMARY KEY,
    rfq_number              VARCHAR(50)              NOT NULL,
    user_id                 VARCHAR(64)              NOT NULL,
    title                   VARCHAR(150)             NOT NULL,
    garment_type            VARCHAR(100)             NOT NULL,
    fabric                  VARCHAR(100)             NOT NULL,
    colors                  VARCHAR(200)             NOT NULL,
    size_breakdown          TEXT                     NOT NULL,
    logo_url                VARCHAR(500),
    design_file_url         VARCHAR(500),
    quantity                INTEGER                  NOT NULL,
    target_unit_price       NUMERIC(12, 2),
    customer_notes          TEXT,
    quoted_unit_price       NUMERIC(12, 2),
    quoted_tax_rate         NUMERIC(5, 2),
    quoted_subtotal         NUMERIC(12, 2),
    quoted_tax_amount       NUMERIC(12, 2),
    quoted_total_amount     NUMERIC(12, 2),
    advance_percentage      NUMERIC(5, 2),
    required_advance_amount NUMERIC(12, 2),
    estimated_lead_days     INTEGER,
    valid_until             DATE,
    admin_notes             TEXT,
    status                  VARCHAR(30)              NOT NULL DEFAULT 'SUBMITTED',
    converted_order_id      BIGINT,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_rfq_number UNIQUE (rfq_number),
    CONSTRAINT fk_rfq_converted_order
        FOREIGN KEY (converted_order_id) REFERENCES orders (order_id),
    CONSTRAINT chk_rfq_quantity_positive CHECK (quantity > 0),
    CONSTRAINT chk_rfq_status CHECK (status IN (
        'SUBMITTED',
        'UNDER_REVIEW',
        'QUOTED',
        'ACCEPTED',
        'REJECTED',
        'EXPIRED'
    ))
);

CREATE INDEX idx_rfq_user_id ON rfq_requests (user_id);
CREATE INDEX idx_rfq_status ON rfq_requests (status);

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_rfq
        FOREIGN KEY (rfq_id) REFERENCES rfq_requests (rfq_id);

CREATE TABLE order_tracking_events (
    tracking_id      BIGSERIAL                PRIMARY KEY,
    order_id         BIGINT                   NOT NULL,
    stage            VARCHAR(30)              NOT NULL,
    location         VARCHAR(150),
    tracking_number  VARCHAR(100),
    remarks          TEXT                     NOT NULL,
    updated_by       VARCHAR(64)              NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_tracking_order
        FOREIGN KEY (order_id) REFERENCES orders (order_id) ON DELETE CASCADE,
    CONSTRAINT chk_tracking_stage CHECK (stage IN (
        'PENDING_PAYMENT',
        'PARTIALLY_PAID',
        'CONFIRMED',
        'IN_PRODUCTION',
        'QUALITY_CHECK',
        'PACKED',
        'DISPATCHED',
        'DELIVERED',
        'CANCELLED'
    ))
);

CREATE INDEX idx_tracking_order_id ON order_tracking_events (order_id);

CREATE TABLE sku_inventory (
    sku_id              BIGINT                   PRIMARY KEY,
    product_id          BIGINT                   NOT NULL,
    sku_code            VARCHAR(100)             NOT NULL UNIQUE,
    product_name        VARCHAR(200)             NOT NULL,
    size                VARCHAR(20)              NOT NULL,
    color               VARCHAR(50)              NOT NULL,
    retail_price        NUMERIC(12, 2)           NOT NULL,
    b2b_bulk_price      NUMERIC(12, 2)           NOT NULL,
    min_b2b_qty         INTEGER                  NOT NULL DEFAULT 10,
    available_quantity  INTEGER                  NOT NULL DEFAULT 0,
    reserved_quantity   INTEGER                  NOT NULL DEFAULT 0,
    version             BIGINT                   NOT NULL DEFAULT 0,
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_sku_available_non_negative CHECK (available_quantity >= 0),
    CONSTRAINT chk_sku_reserved_non_negative  CHECK (reserved_quantity >= 0),
    CONSTRAINT chk_sku_min_b2b_positive       CHECK (min_b2b_qty > 0),
    CONSTRAINT chk_sku_prices_non_negative    CHECK (retail_price >= 0 AND b2b_bulk_price >= 0)
);

INSERT INTO sku_inventory (
    sku_id, product_id, sku_code, product_name, size, color,
    retail_price, b2b_bulk_price, min_b2b_qty, available_quantity, reserved_quantity
) VALUES
    (101, 1, 'LT-POLO-NVY-45Y',   'Organic Cotton School Polo Shirt', '4-5Y',  'Navy Blue',     499.00,  349.00, 10, 120, 0),
    (102, 1, 'LT-POLO-WHT-67Y',   'Organic Cotton School Polo Shirt', '6-7Y',  'Pure White',    549.00,  379.00, 10,  95, 0),
    (201, 2, 'LT-FRCK-PNK-23Y',   'Floral Muslin Summer Frock',       '2-3Y',  'Blush Pink',    799.00,  580.00, 10,  60, 0),
    (202, 2, 'LT-FRCK-YLW-45Y',   'Floral Muslin Summer Frock',       '4-5Y',  'Butter Yellow', 849.00,  610.00, 10,  45, 0),
    (301, 3, 'LT-UNIF-GRY-89Y',   'Complete School Uniform Set',      '8-9Y',  'Slate Grey',   1299.00,  920.00, 20, 200, 0),
    (401, 4, 'LT-KURT-CRM-56Y',   'Festive Handloom Cotton Kurta Set','5-6Y',  'Cream Gold',   1199.00,  890.00, 12,  30, 0);
