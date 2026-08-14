INSERT INTO product_categories (code, name, system_builtin, sort_order, enabled, remark, created_at, updated_at)
SELECT 'OTHER', '其他', TRUE, 50, TRUE, '费用与其他非库存项目', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM product_categories WHERE code = 'OTHER');

CREATE TABLE products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_type VARCHAR(32) NOT NULL,
    name VARCHAR(80) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_products_type_name UNIQUE (product_type, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_products_type_enabled ON products (product_type, enabled, name);

INSERT INTO products (product_type, name, enabled, created_at, updated_at)
VALUES
    ('OTHER', '过磅费', TRUE, NOW(), NOW()),
    ('OTHER', '邮费', TRUE, NOW(), NOW()),
    ('OTHER', '人工费', TRUE, NOW(), NOW());
