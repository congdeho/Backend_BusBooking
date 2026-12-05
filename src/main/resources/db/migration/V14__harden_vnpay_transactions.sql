ALTER TABLE payments
    ADD COLUMN merchant_reference VARCHAR(100) NULL AFTER transaction_id,
    ADD COLUMN response_code VARCHAR(10) NULL AFTER merchant_reference,
    ADD COLUMN transaction_status VARCHAR(10) NULL AFTER response_code,
    ADD COLUMN bank_code VARCHAR(30) NULL AFTER transaction_status,
    ADD COLUMN gateway_pay_date DATETIME(6) NULL AFTER bank_code,
    ADD COLUMN gateway_metadata TEXT NULL AFTER gateway_pay_date,
    ADD COLUMN version BIGINT NULL DEFAULT 0 AFTER status;

UPDATE payments SET version = 0 WHERE version IS NULL;
ALTER TABLE payments MODIFY COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX uk_payments_merchant_reference ON payments (merchant_reference);
CREATE INDEX idx_payments_booking_status ON payments (booking_id, status);
CREATE INDEX idx_payments_transaction_id ON payments (transaction_id);
