CREATE TABLE payments (
    id                       BIGSERIAL PRIMARY KEY,
    payment_reference        VARCHAR(32)   NOT NULL,
    merchant_id              BIGINT        NOT NULL,
    amount                   NUMERIC(19,2) NOT NULL,
    currency                 VARCHAR(8)    NOT NULL,
    customer_name            VARCHAR(120),
    customer_email           VARCHAR(190),
    customer_mobile          VARCHAR(20),
    description              VARCHAR(500),
    status                   VARCHAR(20)   NOT NULL,
    gateway_transaction_id   VARCHAR(64),
    payment_method           VARCHAR(20),
    created_at               TIMESTAMPTZ   NOT NULL,
    updated_at               TIMESTAMPTZ   NOT NULL,
    completed_at             TIMESTAMPTZ
);

ALTER TABLE payments ADD CONSTRAINT uk_payments_payment_reference UNIQUE (payment_reference);

CREATE INDEX idx_payments_merchant_id          ON payments (merchant_id);
CREATE INDEX idx_payments_status               ON payments (status);
CREATE INDEX idx_payments_created_at           ON payments (created_at);

ALTER TABLE payments
    ADD CONSTRAINT fk_payments_merchant FOREIGN KEY (merchant_id) REFERENCES users (id);
