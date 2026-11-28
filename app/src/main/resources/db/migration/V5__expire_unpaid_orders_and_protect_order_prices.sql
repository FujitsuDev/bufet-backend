ALTER TABLE orders
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN expires_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT (now() + interval '2 hours');

-- Preserve the age of existing unpaid reservations where timestamps are available.
UPDATE orders o SET created_at = r.created_at, expires_at = r.created_at + interval '2 hours'
FROM (SELECT order_id, min(created_at) AS created_at FROM stock_reservations GROUP BY order_id) r
WHERE o.id = r.order_id;

CREATE INDEX ix_orders_unpaid_expiration ON orders (expires_at) WHERE status = 'NOT_PAID';
ALTER TABLE order_items ADD CONSTRAINT ck_order_items_price_positive CHECK (price_per_unit > 0);
ALTER TABLE orders ADD CONSTRAINT ck_orders_total_price_nonnegative CHECK (total_price >= 0);
