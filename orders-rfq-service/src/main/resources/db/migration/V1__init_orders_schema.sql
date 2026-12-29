-- ============================================================================
-- Little-Threads: Orders, Custom Orders (RFQ) & Tracking Service
-- Flyway V1 Initial Schema (PostgreSQL 16+)
-- ============================================================================

CREATE TABLE orders (
    order_id      BIGSERIAL                PRIMARY KEY,
    user_id       VARCHAR(64)              NOT NULL,
    order_number  VARCHAR(50)              NOT NULL,
    order_type    VARCHAR(20)              NOT NULL,
    subtotal      NUMERIC(12, 2)           NOT NULL DEFAULT 0.00,
    tax_amount    NUMERIC(12, 2)           NOT NULL DEFAULT 0.00,
    total_amount  NUMERIC(12, 2)           NOT NULL DEFAULT 0.00,
    advance_paid  NUMERIC(12, 2)           NOT NULL DEFAULT 0.00,
    balance_due   NUMERIC(12, 2)           NOT NULL DEFAULT 0.00,
    status        VARCHAR(30)              NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_orders_order_number
        UNIQUE (order_number),
    CONSTRAINT chk_orders_order_type
        CHECK (order_type IN ('B2C_RETAIL', 'B2B_STOCK', 'B2B_CUSTOM')),
    CONSTRAINT chk_orders_status
        CHECK (status IN (
            'PENDING_PAYMENT',
            'PARTIALLY_PAID',
            'CONFIRMED',
            'IN_PRODUCTION',
            'QUALITY_CHECK',
            'PACKED',
            'DISPATCHED',
            'DELIVERED',
            'CANCELLED'
        )),
    CONSTRAINT chk_orders_amounts_non_negative
        CHECK (
            subtotal >= 0
            AND tax_amount >= 0
            AND total_amount >= 0
            AND advance_paid >= 0
            AND balance_due >= 0
        ),
    CONSTRAINT chk_orders_advance_lte_total
        CHECK (advance_paid <= total_amount),
    CONSTRAINT chk_orders_total_matches
        CHECK (total_amount = subtotal + tax_amount),
    CONSTRAINT chk_orders_balance_matches
        CHECK (balance_due = total_amount - advance_paid)
);

-- Note: uq_orders_order_number already creates a unique B-tree index on order_number.
CREATE INDEX idx_orders_user_id ON orders (user_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_created_at ON orders (created_at);

CREATE TABLE order_items (
    item_id     BIGSERIAL      PRIMARY KEY,
    order_id    BIGINT         NOT NULL,
    product_id  BIGINT         NOT NULL,
    sku_id      BIGINT         NOT NULL,
    quantity    INTEGER        NOT NULL,
    unit_price  NUMERIC(12, 2) NOT NULL,
    line_total  NUMERIC(12, 2) NOT NULL,

    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (order_id) ON DELETE CASCADE,
    CONSTRAINT uq_order_items_order_sku
        UNIQUE (order_id, sku_id),
    CONSTRAINT chk_order_items_quantity_positive
        CHECK (quantity > 0),
    CONSTRAINT chk_order_items_unit_price_non_negative
        CHECK (unit_price >= 0),
    CONSTRAINT chk_order_items_line_total_non_negative
        CHECK (line_total >= 0),
    CONSTRAINT chk_order_items_line_total_matches
        CHECK (line_total = unit_price * quantity)
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);
