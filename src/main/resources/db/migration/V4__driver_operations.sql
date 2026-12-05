CALL add_column_if_missing('drivers','license_class','VARCHAR(20)');
CALL add_column_if_missing('drivers','license_expiry','DATE');
CALL add_column_if_missing('drivers','email','VARCHAR(190)');
CALL add_column_if_missing('drivers','primary_depot_id','BIGINT');
CALL add_column_if_missing('drivers','updated_at','DATETIME(6)');
CALL add_column_if_missing('drivers','version','BIGINT DEFAULT 0');
ALTER TABLE drivers ADD CONSTRAINT fk_driver_primary_depot FOREIGN KEY (primary_depot_id) REFERENCES depots(depot_id);
CREATE INDEX idx_driver_depot_status ON drivers(primary_depot_id, status);
CREATE INDEX idx_driver_license_expiry ON drivers(license_expiry);

CREATE TABLE IF NOT EXISTS driver_documents (
    driver_document_id BIGINT AUTO_INCREMENT PRIMARY KEY, driver_id BIGINT NOT NULL, type VARCHAR(40) NOT NULL,
    document_number VARCHAR(100) NOT NULL, issued_date DATE, expiry_date DATE, file_url VARCHAR(500),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_driver_document_driver FOREIGN KEY (driver_id) REFERENCES drivers(driver_id), INDEX idx_driver_document_expiry(expiry_date)
);

CREATE TABLE IF NOT EXISTS driver_shifts (
    driver_shift_id BIGINT AUTO_INCREMENT PRIMARY KEY, driver_id BIGINT NOT NULL, depot_id BIGINT,
    starts_at TIMESTAMP(6) NOT NULL, ends_at TIMESTAMP(6) NOT NULL, status VARCHAR(30) NOT NULL, note VARCHAR(255),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_driver_shift_driver FOREIGN KEY (driver_id) REFERENCES drivers(driver_id), CONSTRAINT fk_driver_shift_depot FOREIGN KEY (depot_id) REFERENCES depots(depot_id),
    INDEX idx_driver_shift_schedule(driver_id, starts_at, ends_at), INDEX idx_driver_shift_depot(depot_id, starts_at)
);

CREATE TABLE IF NOT EXISTS driver_leaves (
    driver_leave_id BIGINT AUTO_INCREMENT PRIMARY KEY, driver_id BIGINT NOT NULL, from_date DATE NOT NULL, to_date DATE NOT NULL,
    reason VARCHAR(255) NOT NULL, status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_driver_leave_driver FOREIGN KEY (driver_id) REFERENCES drivers(driver_id), INDEX idx_driver_leave_dates(driver_id, from_date, to_date)
);

INSERT IGNORE INTO permissions(code,module,action,description,active) VALUES
('driver.read','driver','read','View drivers and schedules',TRUE),
('driver.manage','driver','manage','Manage driver profiles',TRUE),
('driver.schedule.manage','driver','schedule.manage','Manage driver shifts and leave',TRUE);

INSERT IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name IN ('ADMIN','SUPER_ADMIN','OPERATIONS_MANAGER','DEPOT_MANAGER','DISPATCHER');
