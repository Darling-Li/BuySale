ALTER TABLE purchase_orders
    DROP INDEX idx_purchase_product,
    DROP COLUMN product_type,
    DROP COLUMN product_name,
    DROP COLUMN quantity,
    DROP COLUMN unit_name,
    DROP COLUMN unit_to_jin,
    DROP COLUMN unit_price,
    DROP COLUMN weight_jin,
    DROP COLUMN price_per_jin;

ALTER TABLE sale_orders
    DROP INDEX idx_sale_product,
    DROP COLUMN product_type,
    DROP COLUMN product_name,
    DROP COLUMN quantity,
    DROP COLUMN unit_name,
    DROP COLUMN unit_to_jin,
    DROP COLUMN unit_price,
    DROP COLUMN weight_jin,
    DROP COLUMN price_per_jin;

-- 其他类扣减项目只记录数量和总金额，不参与重量换算。
ALTER TABLE sale_order_items
    MODIFY COLUMN unit_name VARCHAR(20) NULL,
    MODIFY COLUMN unit_to_jin DECIMAL(18, 4) NULL,
    MODIFY COLUMN unit_price DECIMAL(18, 4) NULL,
    MODIFY COLUMN weight_jin DECIMAL(18, 2) NULL,
    MODIFY COLUMN price_per_jin DECIMAL(18, 4) NULL;
