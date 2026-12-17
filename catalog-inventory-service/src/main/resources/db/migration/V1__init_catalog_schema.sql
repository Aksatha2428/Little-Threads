-- ============================================================================
-- Little-Threads: Catalog & Inventory Service Initial Schema (MySQL 8+)
-- Pattern: Parent (products) -> Child SKU (product_variants) -> Stock (inventory)
-- ============================================================================

-- 1. Categories: Groups products into top-level sections (e.g., Dresses, T-Shirts).
CREATE TABLE categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,          -- Display name of the category
    slug        VARCHAR(120) NOT NULL UNIQUE,          -- URL-friendly identifier (e.g., boys-tshirts)
    description TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Products: The parent clothing item (e.g., "Cotton Polo Shirt"), shared across sizes/colors.
CREATE TABLE products (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id  BIGINT NOT NULL,                      -- Links this product to a category
    name         VARCHAR(200) NOT NULL,
    description  TEXT,
    brand        VARCHAR(100),
    fabric       VARCHAR(100),                         -- Material info (e.g., 100% Organic Cotton)
    gender_group VARCHAR(20) NOT NULL,                 -- Target group: BOYS, GIRLS, or UNISEX
    is_active    BOOLEAN NOT NULL DEFAULT TRUE,        -- Soft toggle to hide discontinued items
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Product Variants: A specific size and color combination (SKU) of a parent product.
CREATE TABLE product_variants (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id     BIGINT NOT NULL,                    -- Links back to the parent product
    sku            VARCHAR(100) NOT NULL UNIQUE,       -- Unique Stock Keeping Unit code
    size           VARCHAR(20) NOT NULL,               -- Age/size label (e.g., 2-3Y, 4-5Y)
    color          VARCHAR(50) NOT NULL,
    retail_price   DECIMAL(10, 2) NOT NULL,            -- Standard single-unit B2C price
    b2b_bulk_price DECIMAL(10, 2),                     -- Discounted wholesale price per unit
    min_b2b_qty    INT DEFAULT 10,                     -- Minimum quantity required for B2B bulk pricing
    image_url      VARCHAR(500),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_variants_product
        FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Inventory: Tracks real-time stock counts for each individual variant (1-to-1 with SKU).
CREATE TABLE inventory (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    variant_id          BIGINT NOT NULL UNIQUE,        -- One inventory row per variant
    available_quantity  INT NOT NULL DEFAULT 0,        -- Units ready to be purchased
    reserved_quantity   INT NOT NULL DEFAULT 0,        -- Units temporarily held for pending orders
    low_stock_threshold INT NOT NULL DEFAULT 5,        -- Alert level when available stock gets low
    version             BIGINT NOT NULL DEFAULT 0,     -- Optimistic locking version to prevent overselling
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_inventory_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Carts: Holds a shopper's active basket.
CREATE TABLE carts (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    VARCHAR(64) NOT NULL UNIQUE,            -- Opaque user ID from Identity service (no cross-service FK)
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Cart Items: Individual SKU lines inside a shopper's cart.
CREATE TABLE cart_items (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id    BIGINT NOT NULL,                        -- Parent cart; deleted automatically if cart is deleted
    variant_id BIGINT NOT NULL,                        -- Specific size/color SKU added to the cart
    quantity   INT NOT NULL,
    added_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cart_items_cart
        FOREIGN KEY (cart_id) REFERENCES carts (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (id),
    CONSTRAINT uq_cart_items_cart_variant
        UNIQUE (cart_id, variant_id)                   -- Prevents duplicate rows for the same SKU in one cart
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
