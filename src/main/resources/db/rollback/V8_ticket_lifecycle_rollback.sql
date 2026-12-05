-- Destructive rollback: export scan/event audit data before execution.
DROP TABLE IF EXISTS check_in_records;DROP TABLE IF EXISTS ticket_events;
ALTER TABLE tickets DROP INDEX uk_ticket_code;
ALTER TABLE tickets DROP COLUMN version,DROP COLUMN issued_at,DROP COLUMN qr_nonce,DROP COLUMN qr_payload,DROP COLUMN ticket_code;
UPDATE tickets SET status='BOOKED' WHERE status='ISSUED';
