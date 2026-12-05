-- A checkout which never produced a successful payment is not a cancelled ticket.
-- Reclassify legacy/test rows so cancellation and refund metrics only describe
-- tickets that had actually been confirmed and paid.
UPDATE bookings b
SET b.status = 'EXPIRED',
    b.cancellation_reason = COALESCE(b.cancellation_reason, 'Checkout chưa hoàn tất hoặc đã hết hạn')
WHERE b.status = 'CANCELLED'
  AND NOT EXISTS (
      SELECT 1
      FROM payments p
      WHERE p.booking_id = b.booking_id
        AND p.status = 'SUCCESS'
  );
