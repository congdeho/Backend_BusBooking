-- Destructive rollback: export booking history first.
DROP TABLE IF EXISTS booking_history;
ALTER TABLE bookings DROP INDEX uk_booking_code;
ALTER TABLE bookings DROP INDEX idx_booking_search;
ALTER TABLE bookings DROP COLUMN version,DROP COLUMN cancellation_reason,DROP COLUMN sales_channel,DROP COLUMN booking_code;
