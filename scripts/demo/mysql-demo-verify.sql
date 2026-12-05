SET NAMES utf8mb4;
SELECT 'depots' module,COUNT(*) records FROM depots WHERE code LIKE 'DEMO-%'
UNION ALL SELECT 'buses',COUNT(*) FROM buses WHERE license_plate LIKE '%DEMO%'
UNION ALL SELECT 'drivers',COUNT(*) FROM drivers WHERE license_number LIKE 'DEMO-%'
UNION ALL SELECT 'routes',COUNT(*) FROM routes WHERE code LIKE 'DEMO-%' OR code LIKE 'REV-DEMO-%'
UNION ALL SELECT 'trips',COUNT(*) FROM schedules WHERE boarding_gate LIKE 'DEMO-%'
UNION ALL SELECT 'customers',COUNT(*) FROM users u JOIN roles r ON r.role_id=u.role_id WHERE r.role_name='CUSTOMER' AND u.email LIKE '%@example.com'
UNION ALL SELECT 'bookings',COUNT(*) FROM bookings WHERE booking_code LIKE 'DEMO-%'
UNION ALL SELECT 'payments',COUNT(*) FROM payments WHERE transaction_id LIKE 'DEMO-%'
UNION ALL SELECT 'tickets',COUNT(*) FROM tickets WHERE ticket_code LIKE 'DEMO-%'
UNION ALL SELECT 'maintenance',COUNT(*) FROM maintenance_work_orders WHERE code LIKE 'DEMO-%';

SELECT 'staff' module,COUNT(*) records FROM staff_profiles WHERE employee_code LIKE 'DEMO-%'
UNION ALL SELECT 'refunds',COUNT(*) FROM refunds r JOIN payments p ON p.payment_id=r.payment_id WHERE p.transaction_id LIKE 'DEMO-%'
UNION ALL SELECT 'support',COUNT(*) FROM support_cases WHERE case_code LIKE 'SUP-DEMO-%'
UNION ALL SELECT 'vehicle_expenses',COUNT(*) FROM vehicle_expenses WHERE note LIKE 'DEMO%';

SELECT b.booking_code,b.status booking_status,p.status payment_status,COUNT(DISTINCT bs.seat_id) seats,COUNT(DISTINCT t.ticket_id) tickets
FROM bookings b LEFT JOIN payments p ON p.booking_id=b.booking_id LEFT JOIN booking_seats bs ON bs.booking_id=b.booking_id LEFT JOIN tickets t ON t.booking_id=b.booking_id
WHERE b.booking_code LIKE 'DEMO-%' GROUP BY b.booking_id,b.booking_code,b.status,p.status ORDER BY b.booking_code;

SELECT s.boarding_gate,s.status,s.available_seats,
SUM(i.status='AVAILABLE') inventory_available,SUM(i.status='HELD') inventory_held,SUM(i.status='BOOKED') inventory_booked
FROM schedules s JOIN trip_seat_inventory i ON i.schedule_id=s.schedule_id
WHERE s.boarding_gate LIKE 'DEMO-%' GROUP BY s.schedule_id,s.boarding_gate,s.status,s.available_seats ORDER BY s.boarding_gate;
