CREATE INDEX idx_inventory_transaction_scope
    ON inventory_transactions (warehouse_id, product_type, product_name, occurred_at, id);
