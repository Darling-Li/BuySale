-- 买卖管理系统：当前完整表结构（MySQL 8+）
-- 本文件只维护最终表结构；初始数据与数据迁移请执行 backend/src/main/resources/db/migration 下的 Flyway 脚本。
-- 维护约定：每次新增、删除或修改数据库字段、索引、约束时，必须同步更新本文件。

CREATE TABLE system_roles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(60) NOT NULL,
    description VARCHAR(255),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_system_roles_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE system_users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    display_name VARCHAR(80),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_system_users_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE system_user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    INDEX idx_system_user_roles_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_categories (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(80) NOT NULL,
    system_builtin BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_product_categories_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_units (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(20) NOT NULL,
    unit_to_jin DECIMAL(18, 4) NOT NULL,
    system_builtin BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_product_units_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_type VARCHAR(32) NOT NULL,
    name VARCHAR(80) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_products_type_name UNIQUE (product_type, name),
    INDEX idx_products_type_enabled (product_type, enabled, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE warehouses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    address VARCHAR(255),
    contact_name VARCHAR(60),
    contact_phone VARCHAR(30),
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE customer_companies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_type VARCHAR(20) NOT NULL DEFAULT 'COMPANY',
    company_name VARCHAR(120) NOT NULL,
    contact_name VARCHAR(60),
    contact_phone VARCHAR(30),
    address VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_customer_companies_name UNIQUE (company_name),
    CONSTRAINT uk_customer_companies_phone UNIQUE (contact_phone),
    INDEX idx_customer_companies_phone (contact_phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE purchase_orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_type VARCHAR(32) NULL,
    product_name VARCHAR(80) NULL,
    warehouse_id BIGINT NOT NULL,
    counterparty_name VARCHAR(80) NOT NULL,
    counterparty_phone VARCHAR(30),
    counterparty_province VARCHAR(40),
    counterparty_city VARCHAR(60),
    counterparty_county VARCHAR(80),
    counterparty_address_detail VARCHAR(255),
    quantity DECIMAL(18, 2) NULL,
    unit_name VARCHAR(20) NULL,
    unit_to_jin DECIMAL(18, 4) NULL,
    unit_price DECIMAL(18, 4) NULL,
    weight_jin DECIMAL(18, 2) NULL,
    price_per_jin DECIMAL(18, 4) NULL,
    total_amount DECIMAL(18, 2) NOT NULL,
    purchased_at DATE NOT NULL,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_purchase_date (purchased_at),
    INDEX idx_purchase_product (product_type, product_name),
    INDEX idx_purchase_warehouse (warehouse_id),
    INDEX idx_purchase_phone (counterparty_phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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
    updated_at DATETIME NOT NULL,
    INDEX idx_purchase_order_items_order (purchase_order_id),
    INDEX idx_purchase_order_items_product (product_type, product_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sale_orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_type VARCHAR(32) NULL,
    product_name VARCHAR(80) NULL,
    warehouse_id BIGINT NOT NULL,
    buyer_type VARCHAR(20) NOT NULL DEFAULT 'PERSONAL',
    buyer_name VARCHAR(80) NOT NULL,
    buyer_contact_name VARCHAR(60) NULL,
    buyer_phone VARCHAR(30),
    buyer_province VARCHAR(40),
    buyer_city VARCHAR(60),
    buyer_county VARCHAR(80),
    buyer_address_detail VARCHAR(255),
    quantity DECIMAL(18, 2) NULL,
    unit_name VARCHAR(20) NULL,
    unit_to_jin DECIMAL(18, 4) NULL,
    unit_price DECIMAL(18, 4) NULL,
    weight_jin DECIMAL(18, 2) NULL,
    price_per_jin DECIMAL(18, 4) NULL,
    total_amount DECIMAL(18, 2) NOT NULL,
    sold_at DATE NOT NULL,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_sale_date (sold_at),
    INDEX idx_sale_product (product_type, product_name),
    INDEX idx_sale_warehouse (warehouse_id),
    INDEX idx_sale_phone (buyer_phone),
    INDEX idx_sale_phone_type (buyer_phone, buyer_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sale_order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sale_order_id BIGINT NOT NULL,
    inventory_item_id BIGINT NULL,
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
    updated_at DATETIME NOT NULL,
    INDEX idx_sale_order_items_order (sale_order_id),
    INDEX idx_sale_order_items_inventory (inventory_item_id),
    INDEX idx_sale_order_items_product (product_type, product_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sale_settlements (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sale_order_id BIGINT NOT NULL,
    purchase_order_id BIGINT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    settled_at DATETIME NOT NULL,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_sale_settlements_order (sale_order_id),
    INDEX idx_sale_settlements_purchase (purchase_order_id),
    INDEX idx_sale_settlements_time (settled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inventory_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    warehouse_id BIGINT NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    product_name VARCHAR(80) NOT NULL,
    quantity_jin DECIMAL(18, 2) NOT NULL,
    average_cost_per_jin DECIMAL(18, 4) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_inventory_scope UNIQUE (warehouse_id, product_type, product_name),
    INDEX idx_inventory_product (product_type, product_name),
    INDEX idx_inventory_warehouse (warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inventory_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    transaction_type VARCHAR(32) NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    business_id BIGINT NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    product_name VARCHAR(80) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    weight_jin DECIMAL(18, 2) NOT NULL,
    price_per_jin DECIMAL(18, 4) NOT NULL,
    occurred_at DATETIME NOT NULL,
    remark VARCHAR(500),
    INDEX idx_inventory_transaction_business (business_type, business_id),
    INDEX idx_inventory_transaction_time (occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    role_name VARCHAR(40) NOT NULL,
    method VARCHAR(16) NOT NULL,
    path VARCHAR(255) NOT NULL,
    action_name VARCHAR(120) NOT NULL,
    request_params MEDIUMTEXT,
    status_code INT NOT NULL,
    ip_address VARCHAR(80),
    user_agent VARCHAR(255),
    occurred_at DATETIME NOT NULL,
    INDEX idx_audit_logs_time (occurred_at),
    INDEX idx_audit_logs_user (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
