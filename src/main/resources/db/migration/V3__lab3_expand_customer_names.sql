ALTER TABLE customers
    ADD COLUMN first_name VARCHAR(255),
    ADD COLUMN last_name VARCHAR(255);

CREATE FUNCTION split_customer_name(p_full_name TEXT)
RETURNS TABLE (first_name TEXT, last_name TEXT)
LANGUAGE sql
IMMUTABLE
STRICT
AS $$
    SELECT
        CASE
            WHEN separator > 0 AND separator < length(p_full_name)
                THEN left(p_full_name, separator - 1)
            ELSE p_full_name
        END,
        CASE
            WHEN separator > 0 AND separator < length(p_full_name)
                THEN substr(p_full_name, separator + 1)
            ELSE ''
        END
    FROM (SELECT strpos(p_full_name, ' ') AS separator) AS name_parts;
$$;

CREATE FUNCTION sync_customer_names()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    split_from_full_name BOOLEAN;
BEGIN
    IF TG_OP = 'INSERT' THEN
        split_from_full_name := NEW.full_name IS NOT NULL;
    ELSIF NEW.full_name IS DISTINCT FROM OLD.full_name THEN
        split_from_full_name := TRUE;
    ELSIF NEW.first_name IS DISTINCT FROM OLD.first_name
        OR NEW.last_name IS DISTINCT FROM OLD.last_name THEN
        split_from_full_name := FALSE;
    ELSE
        RETURN NEW;
    END IF;

    IF split_from_full_name THEN
        SELECT parts.first_name, parts.last_name
        INTO NEW.first_name, NEW.last_name
        FROM split_customer_name(NEW.full_name) AS parts;
    ELSE
        NEW.full_name := CASE
            WHEN NEW.last_name = '' THEN NEW.first_name
            ELSE NEW.first_name || ' ' || NEW.last_name
        END;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER customers_sync_names
BEFORE INSERT OR UPDATE OF full_name, first_name, last_name ON customers
FOR EACH ROW
EXECUTE FUNCTION sync_customer_names();