CREATE TABLE order_number_sequences (
    number_prefix CHAR(10) PRIMARY KEY,
    last_number SMALLINT UNSIGNED NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE purchase_orders ADD COLUMN order_no CHAR(14) NULL AFTER id;

UPDATE purchase_orders AS orders
JOIN (
    SELECT id, CONCAT('BY', DATE_FORMAT(purchased_at, '%Y%m%d'),
                      LPAD(ROW_NUMBER() OVER (PARTITION BY purchased_at ORDER BY id), 4, '0')) AS order_no
    FROM purchase_orders
) AS numbered ON numbered.id = orders.id
SET orders.order_no = numbered.order_no;

ALTER TABLE purchase_orders
    MODIFY COLUMN order_no CHAR(14) NOT NULL,
    ADD UNIQUE KEY uk_purchase_order_no (order_no);

INSERT INTO order_number_sequences (number_prefix, last_number)
SELECT CONCAT('BY', DATE_FORMAT(purchased_at, '%Y%m%d')), COUNT(*)
FROM purchase_orders
GROUP BY purchased_at;

ALTER TABLE sale_orders ADD COLUMN order_no CHAR(14) NULL AFTER id;

UPDATE sale_orders AS orders
JOIN (
    SELECT id, CONCAT('XS', DATE_FORMAT(sold_at, '%Y%m%d'),
                      LPAD(ROW_NUMBER() OVER (PARTITION BY sold_at ORDER BY id), 4, '0')) AS order_no
    FROM sale_orders
) AS numbered ON numbered.id = orders.id
SET orders.order_no = numbered.order_no;

ALTER TABLE sale_orders
    MODIFY COLUMN order_no CHAR(14) NOT NULL,
    ADD UNIQUE KEY uk_sale_order_no (order_no);

INSERT INTO order_number_sequences (number_prefix, last_number)
SELECT CONCAT('XS', DATE_FORMAT(sold_at, '%Y%m%d')), COUNT(*)
FROM sale_orders
GROUP BY sold_at;
