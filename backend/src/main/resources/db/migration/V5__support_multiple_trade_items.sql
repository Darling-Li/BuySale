ALTER TABLE purchase_orders
    MODIFY product_type VARCHAR(32) NULL,
    MODIFY product_name VARCHAR(80) NULL,
    MODIFY quantity DECIMAL(18, 2) NULL,
    MODIFY unit_name VARCHAR(20) NULL,
    MODIFY unit_to_jin DECIMAL(18, 4) NULL,
    MODIFY unit_price DECIMAL(18, 4) NULL,
    MODIFY weight_jin DECIMAL(18, 2) NULL,
    MODIFY price_per_jin DECIMAL(18, 4) NULL;

ALTER TABLE sale_orders
    MODIFY product_type VARCHAR(32) NULL,
    MODIFY product_name VARCHAR(80) NULL,
    MODIFY quantity DECIMAL(18, 2) NULL,
    MODIFY unit_name VARCHAR(20) NULL,
    MODIFY unit_to_jin DECIMAL(18, 4) NULL,
    MODIFY unit_price DECIMAL(18, 4) NULL,
    MODIFY weight_jin DECIMAL(18, 2) NULL,
    MODIFY price_per_jin DECIMAL(18, 4) NULL;

CREATE TABLE purchase_order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    purchase_order_id BIGINT NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    product_name VARCHAR(80) NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_name VARCHAR(20) NOT NULL,
    unit_to_jin DECIMAL(18, 4) NOT NULL,
    unit_price DECIMAL(18, 4) NOT NULL,
    weight_jin DECIMAL(18, 2) NOT NULL,
    price_per_jin DECIMAL(18, 4) NOT NULL,
    total_amount DECIMAL(18, 2) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sale_order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sale_order_id BIGINT NOT NULL,
    inventory_item_id BIGINT NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    product_name VARCHAR(80) NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_name VARCHAR(20) NOT NULL,
    unit_to_jin DECIMAL(18, 4) NOT NULL,
    unit_price DECIMAL(18, 4) NOT NULL,
    weight_jin DECIMAL(18, 2) NOT NULL,
    price_per_jin DECIMAL(18, 4) NOT NULL,
    total_amount DECIMAL(18, 2) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_purchase_order_items_order ON purchase_order_items (purchase_order_id);
CREATE INDEX idx_purchase_order_items_product ON purchase_order_items (product_type, product_name);
CREATE INDEX idx_sale_order_items_order ON sale_order_items (sale_order_id);
CREATE INDEX idx_sale_order_items_inventory ON sale_order_items (inventory_item_id);
CREATE INDEX idx_sale_order_items_product ON sale_order_items (product_type, product_name);
