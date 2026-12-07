CREATE TABLE customers (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    phone VARCHAR(50),
    UNIQUE NULLS NOT DISTINCT (full_name, address, phone)
);

ALTER TABLE orders ADD COLUMN customer_id BIGINT;
ALTER TABLE order_items ADD COLUMN product_id BIGINT;

INSERT INTO customers (full_name, address, phone)
SELECT DISTINCT customer_full_name, customer_address, customer_phone
FROM orders;

UPDATE orders AS o
SET customer_id = c.id
FROM customers AS c
WHERE c.full_name = o.customer_full_name
    AND c.address IS NOT DISTINCT FROM o.customer_address
    AND c.phone IS NOT DISTINCT FROM o.customer_phone;


INSERT INTO products (name, price)
SELECT DISTINCT oi.product_name, oi.product_price
FROM order_items AS oi
WHERE NOT EXISTS (
    SELECT 1
    FROM products AS p
    WHERE p.name = oi.product_name AND p.price = oi.product_price
);

WITH product_matches AS (
    SELECT name, price, MIN(id) AS product_id
    FROM products
    GROUP BY name, price
)
UPDATE order_items AS oi
SET product_id = pm.product_id
FROM product_matches AS pm
WHERE pm.name = oi.product_name AND pm.price = oi.product_price;

ALTER TABLE orders
    ALTER COLUMN customer_id SET NOT NULL,
    ADD CONSTRAINT fk_orders_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id),
    DROP COLUMN customer_full_name,
    DROP COLUMN customer_address,
    DROP COLUMN customer_phone;

ALTER TABLE order_items
    ALTER COLUMN product_id SET NOT NULL,
    ADD CONSTRAINT fk_order_items_product
        FOREIGN KEY (product_id) REFERENCES products (id),
    DROP COLUMN product_name,
    DROP COLUMN product_price;