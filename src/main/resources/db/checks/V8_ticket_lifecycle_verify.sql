SELECT COUNT(*) AS tickets_without_code FROM tickets WHERE ticket_code IS NULL;
SELECT ticket_code,COUNT(*) c FROM tickets GROUP BY ticket_code HAVING c>1;
SELECT COUNT(*) AS invalid_checkins FROM check_in_records c LEFT JOIN tickets t ON t.ticket_id=c.ticket_id WHERE t.ticket_id IS NULL;
SELECT COUNT(*) AS terminal_tickets_with_active_booking FROM tickets t JOIN bookings b ON b.booking_id=t.booking_id WHERE t.status IN('CANCELLED','REFUNDED') AND b.status='CONFIRMED';
