ALTER TABLE customer_companies
    ADD CONSTRAINT uk_customer_companies_phone UNIQUE (contact_phone);

ALTER TABLE sale_orders
    ADD COLUMN buyer_type VARCHAR(20) NOT NULL DEFAULT 'PERSONAL' AFTER warehouse_id,
    ADD COLUMN buyer_contact_name VARCHAR(60) NULL AFTER buyer_name;

CREATE INDEX idx_sale_phone_type ON sale_orders (buyer_phone, buyer_type);
