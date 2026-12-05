SELECT COUNT(*) AS duplicate_inventory_rows FROM (SELECT schedule_id,seat_id,COUNT(*) c FROM trip_seat_inventory GROUP BY schedule_id,seat_id HAVING c>1) x;
SELECT COUNT(*) AS inventory_for_wrong_bus FROM trip_seat_inventory i JOIN schedules s ON s.schedule_id=i.schedule_id JOIN seats st ON st.seat_id=i.seat_id WHERE st.bus_id<>s.bus_id;
SELECT COUNT(*) AS booked_without_booking FROM trip_seat_inventory WHERE status='BOOKED' AND booking_id IS NULL;
SELECT s.schedule_id,s.available_seats,SUM(i.status='AVAILABLE') calculated_available FROM schedules s JOIN trip_seat_inventory i ON i.schedule_id=s.schedule_id GROUP BY s.schedule_id,s.available_seats HAVING s.available_seats<>calculated_available;
