ALTER TABLE cafeterias
    ALTER COLUMN seller_id DROP NOT NULL;

ALTER TABLE cafeterias
    ADD CONSTRAINT uq_cafeterias_seller_id UNIQUE (seller_id);
