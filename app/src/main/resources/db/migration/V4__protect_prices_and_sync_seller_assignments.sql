-- Fail on invalid legacy prices: they must be corrected explicitly before migration.
ALTER TABLE menu_positions
    ALTER COLUMN price_per_unit SET NOT NULL,
    ADD CONSTRAINT ck_menu_positions_price_positive CHECK (price_per_unit > 0);

-- Serialize assignment changes and outbox delivery across application instances.
CREATE TABLE seller_assignment_lock (id INTEGER PRIMARY KEY CHECK (id = 1));
INSERT INTO seller_assignment_lock VALUES (1);

CREATE TABLE seller_assignment_outbox (
    seller_id UUID PRIMARY KEY,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    attempts INTEGER NOT NULL DEFAULT 0
);

INSERT INTO seller_assignment_outbox (seller_id)
SELECT seller_id FROM cafeterias WHERE seller_id IS NOT NULL;
