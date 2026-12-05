CREATE TABLE IF NOT EXISTS trip_seat_inventory (
  inventory_id BIGINT AUTO_INCREMENT PRIMARY KEY, schedule_id BIGINT NOT NULL, seat_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL, price_snapshot DECIMAL(19,2), booking_id BIGINT, hold_token VARCHAR(80), hold_expires_at TIMESTAMP(6),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
  CONSTRAINT uk_trip_seat UNIQUE(schedule_id,seat_id), CONSTRAINT fk_inventory_schedule FOREIGN KEY(schedule_id) REFERENCES schedules(schedule_id),
  CONSTRAINT fk_inventory_seat FOREIGN KEY(seat_id) REFERENCES seats(seat_id), CONSTRAINT fk_inventory_booking FOREIGN KEY(booking_id) REFERENCES bookings(booking_id),
  INDEX idx_inventory_trip_status(schedule_id,status), INDEX idx_inventory_hold_expiry(status,hold_expires_at)
);
CREATE TABLE IF NOT EXISTS seat_holds (
  seat_hold_id BIGINT AUTO_INCREMENT PRIMARY KEY, hold_token VARCHAR(80) NOT NULL UNIQUE, inventory_id BIGINT NOT NULL, booking_id BIGINT,
  expires_at TIMESTAMP(6) NOT NULL, released BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
  CONSTRAINT fk_hold_inventory FOREIGN KEY(inventory_id) REFERENCES trip_seat_inventory(inventory_id), CONSTRAINT fk_hold_booking FOREIGN KEY(booking_id) REFERENCES bookings(booking_id),
  INDEX idx_seat_hold_expiry(released,expires_at)
);

INSERT IGNORE INTO trip_seat_inventory(schedule_id,seat_id,status,price_snapshot,booking_id)
SELECT sch.schedule_id,s.seat_id,
 CASE WHEN EXISTS(SELECT 1 FROM bookings bx JOIN booking_seats bsx ON bsx.booking_id=bx.booking_id WHERE bx.schedule_id=sch.schedule_id AND bsx.seat_id=s.seat_id AND bx.status<>'CANCELLED') THEN 'BOOKED' ELSE 'AVAILABLE' END,
 CAST(r.base_price AS DECIMAL(19,2)),
 (SELECT MIN(bx.booking_id) FROM bookings bx JOIN booking_seats bsx ON bsx.booking_id=bx.booking_id WHERE bx.schedule_id=sch.schedule_id AND bsx.seat_id=s.seat_id AND bx.status<>'CANCELLED')
FROM schedules sch JOIN seats s ON s.bus_id=sch.bus_id JOIN routes r ON r.route_id=sch.route_id
;

UPDATE seats SET status='ACTIVE' WHERE status IN('AVAILABLE','BOOKED');
ALTER TABLE seats ALTER COLUMN status SET DEFAULT 'ACTIVE';

INSERT IGNORE INTO permissions(code,module,action,description,active) VALUES
('trip.inventory.read','trip','inventory.read','View trip seat inventory',TRUE),
('trip.inventory.manage','trip','inventory.manage','Hold, block and release trip seats',TRUE),
('booking.counter.create','booking','counter.create','Create counter bookings',TRUE);
INSERT IGNORE INTO role_permissions(role_id,permission_id)
SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name IN ('ADMIN','SUPER_ADMIN','OPERATIONS_MANAGER','DEPOT_MANAGER','DISPATCHER','CASHIER');
