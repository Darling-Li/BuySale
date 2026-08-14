INSERT INTO product_units (name, unit_to_jin, system_builtin, sort_order, enabled, remark, created_at, updated_at)
SELECT '项', 1.0000, TRUE, 40, TRUE, '用于过磅费、邮费、人工费等非库存项目', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM product_units WHERE name = '项');

ALTER TABLE sale_order_items
    MODIFY inventory_item_id BIGINT NULL;
