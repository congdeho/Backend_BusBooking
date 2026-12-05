CALL add_column_if_missing('bookings','booking_code','VARCHAR(40)');
CALL add_column_if_missing('bookings','sales_channel','VARCHAR(30) DEFAULT ''WEB''');
CALL add_column_if_missing('bookings','cancellation_reason','VARCHAR(255)');
CALL add_column_if_missing('bookings','version','BIGINT DEFAULT 0');
UPDATE bookings SET booking_code=CONCAT('LEGACY-',booking_id) WHERE booking_code IS NULL;
CREATE UNIQUE INDEX uk_booking_code ON bookings(booking_code);
CREATE INDEX idx_booking_search ON bookings(booking_code,status,booking_date);
CREATE TABLE IF NOT EXISTS booking_history(
 booking_history_id BIGINT AUTO_INCREMENT PRIMARY KEY,booking_id BIGINT NOT NULL,from_status VARCHAR(40) NOT NULL,to_status VARCHAR(40) NOT NULL,
 reason VARCHAR(255),actor_user_id BIGINT,occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_booking_history_booking FOREIGN KEY(booking_id) REFERENCES bookings(booking_id),INDEX idx_booking_history(booking_id,occurred_at)
);
INSERT IGNORE INTO permissions(code,module,action,description,active)VALUES
('booking.read','booking','read','View bookings',TRUE),('booking.manage','booking','manage','Manage and cancel bookings',TRUE);
INSERT IGNORE INTO role_permissions(role_id,permission_id)SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name IN('ADMIN','SUPER_ADMIN','OPERATIONS_MANAGER','DEPOT_MANAGER','DISPATCHER','CASHIER','CUSTOMER_SUPPORT');
