UPDATE customers AS c
SET (first_name, last_name) = (
    SELECT parts.first_name, parts.last_name
    FROM split_customer_name(c.full_name) AS parts
)
WHERE c.first_name IS NULL OR c.last_name IS NULL;

CREATE UNIQUE INDEX customers_name_contact_idx
    ON customers (first_name, last_name, address, phone)
    NULLS NOT DISTINCT;