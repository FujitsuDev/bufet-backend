CREATE TABLE order_payments (
    order_id BIGINT PRIMARY KEY REFERENCES orders (id),
    charge_key UUID NOT NULL UNIQUE,
    amount NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    state VARCHAR(20) NOT NULL,
    payment_reference VARCHAR(255),
    refund_key UUID UNIQUE,
    CONSTRAINT ck_order_payments_state CHECK (
        (state = 'CHARGE_PENDING' AND payment_reference IS NULL AND refund_key IS NULL)
        OR (state = 'CHARGED' AND payment_reference IS NOT NULL AND refund_key IS NULL)
        OR (state IN ('REFUND_PENDING', 'REFUNDED')
            AND payment_reference IS NOT NULL AND refund_key IS NOT NULL)
    )
);
