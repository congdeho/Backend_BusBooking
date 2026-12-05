-- Destructive rollback. Export holds/inventory and ensure no active sales are running first.
UPDATE seats st SET status=CASE WHEN EXISTS(SELECT 1 FROM trip_seat_inventory i WHERE i.seat_id=st.seat_id AND i.status='BOOKED') THEN 'BOOKED' ELSE 'AVAILABLE' END;
ALTER TABLE seats ALTER COLUMN status SET DEFAULT 'AVAILABLE';
DROP TABLE IF EXISTS seat_holds;
DROP TABLE IF EXISTS trip_seat_inventory;
