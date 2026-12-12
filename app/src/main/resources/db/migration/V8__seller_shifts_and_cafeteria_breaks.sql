ALTER TABLE cafeterias ADD COLUMN on_break BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE cafeteria_sellers ADD CONSTRAINT uq_seller_cafeteria_assignment UNIQUE (seller_id, cafeteria_id);

CREATE TABLE seller_shifts (
    seller_id UUID PRIMARY KEY,
    cafeteria_id BIGINT NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL CHECK (ends_at > starts_at),
    FOREIGN KEY (seller_id, cafeteria_id)
        REFERENCES cafeteria_sellers (seller_id, cafeteria_id) ON DELETE CASCADE
);
CREATE INDEX idx_seller_shifts_cafeteria ON seller_shifts (cafeteria_id);
