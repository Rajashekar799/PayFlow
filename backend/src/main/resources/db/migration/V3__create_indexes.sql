-- Composite index for the most common merchant query pattern: filter by
-- merchant + status + creation window, ordered by creation time.
CREATE INDEX idx_payments_merchant_status_created
    ON payments (merchant_id, status, created_at);

-- Unique index for idempotent webhook processing by gateway transaction id.
CREATE UNIQUE INDEX uk_payments_gateway_txn_id ON payments (gateway_transaction_id);
