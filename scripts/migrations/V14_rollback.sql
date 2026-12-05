DROP INDEX idx_payments_transaction_id ON payments;
DROP INDEX idx_payments_booking_status ON payments;
DROP INDEX uk_payments_merchant_reference ON payments;

ALTER TABLE payments
    DROP COLUMN version,
    DROP COLUMN gateway_metadata,
    DROP COLUMN gateway_pay_date,
    DROP COLUMN bank_code,
    DROP COLUMN transaction_status,
    DROP COLUMN response_code,
    DROP COLUMN merchant_reference;
