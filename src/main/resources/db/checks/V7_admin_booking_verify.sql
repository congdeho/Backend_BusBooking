SELECT COUNT(*) AS bookings_without_code FROM bookings WHERE booking_code IS NULL;
SELECT booking_code,COUNT(*) c FROM bookings GROUP BY booking_code HAVING c>1;
SELECT COUNT(*) AS cancelled_with_booked_inventory FROM bookings b JOIN trip_seat_inventory i ON i.booking_id=b.booking_id WHERE b.status='CANCELLED' AND i.status='BOOKED';
SELECT COUNT(*) AS orphan_history FROM booking_history h LEFT JOIN bookings b ON b.booking_id=h.booking_id WHERE b.booking_id IS NULL;
