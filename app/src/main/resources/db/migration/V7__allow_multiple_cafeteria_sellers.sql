CREATE TABLE cafeteria_sellers (
    seller_id UUID PRIMARY KEY,
    cafeteria_id BIGINT NOT NULL REFERENCES cafeterias (id) ON DELETE CASCADE
);

CREATE INDEX idx_cafeteria_sellers_cafeteria ON cafeteria_sellers (cafeteria_id);

INSERT INTO cafeteria_sellers (seller_id, cafeteria_id)
SELECT seller_id, id FROM cafeterias WHERE seller_id IS NOT NULL;

ALTER TABLE cafeterias DROP COLUMN seller_id;
