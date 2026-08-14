CREATE TABLE customer_companies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_name VARCHAR(120) NOT NULL,
    contact_name VARCHAR(60),
    contact_phone VARCHAR(30),
    address VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_customer_companies_name UNIQUE (company_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE sale_settlements
    ADD COLUMN purchase_order_id BIGINT NULL AFTER sale_order_id;

CREATE INDEX idx_customer_companies_phone ON customer_companies (contact_phone);
CREATE INDEX idx_sale_settlements_purchase ON sale_settlements (purchase_order_id);
