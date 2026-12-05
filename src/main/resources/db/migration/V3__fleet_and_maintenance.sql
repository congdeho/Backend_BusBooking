DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE add_column_if_missing(IN target_table VARCHAR(64), IN target_column VARCHAR(64), IN column_definition TEXT)
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name=target_table AND column_name=target_column) THEN
        SET @ddl=CONCAT('ALTER TABLE `',target_table,'` ADD COLUMN `',target_column,'` ',column_definition);
        PREPARE migration_stmt FROM @ddl;
        EXECUTE migration_stmt;
        DEALLOCATE PREPARE migration_stmt;
    END IF;
END$$
DELIMITER ;

CALL add_column_if_missing('buses','manufacturer','VARCHAR(100)');
CALL add_column_if_missing('buses','model_name','VARCHAR(100)');
CALL add_column_if_missing('buses','manufacture_year','INT');
CALL add_column_if_missing('buses','current_depot_id','BIGINT');
CALL add_column_if_missing('buses','odometer_km','BIGINT DEFAULT 0');
CALL add_column_if_missing('buses','registration_expiry','DATE');
CALL add_column_if_missing('buses','inspection_expiry','DATE');
CALL add_column_if_missing('buses','insurance_expiry','DATE');
CALL add_column_if_missing('buses','version','BIGINT DEFAULT 0');
ALTER TABLE buses ADD CONSTRAINT fk_buses_current_depot FOREIGN KEY (current_depot_id) REFERENCES depots(depot_id);

CREATE TABLE IF NOT EXISTS vendors (
    vendor_id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL, phone VARCHAR(30), email VARCHAR(190), address VARCHAR(255), active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS maintenance_work_orders (
    work_order_id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(40) NOT NULL UNIQUE, bus_id BIGINT NOT NULL, vendor_id BIGINT,
    type VARCHAR(30) NOT NULL, status VARCHAR(30) NOT NULL, description VARCHAR(255) NOT NULL,
    scheduled_at TIMESTAMP(6), started_at TIMESTAMP(6), completed_at TIMESTAMP(6), odometer_km BIGINT,
    total_cost DECIMAL(19,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_work_order_bus FOREIGN KEY (bus_id) REFERENCES buses(bus_id), CONSTRAINT fk_work_order_vendor FOREIGN KEY (vendor_id) REFERENCES vendors(vendor_id),
    INDEX idx_work_order_bus_status(bus_id, status), INDEX idx_work_order_schedule(scheduled_at)
);

CREATE TABLE IF NOT EXISTS maintenance_items (
    maintenance_item_id BIGINT AUTO_INCREMENT PRIMARY KEY, work_order_id BIGINT NOT NULL, description VARCHAR(200) NOT NULL,
    quantity INT DEFAULT 1, unit_cost DECIMAL(19,2), total_cost DECIMAL(19,2),
    CONSTRAINT fk_maintenance_item_order FOREIGN KEY (work_order_id) REFERENCES maintenance_work_orders(work_order_id)
);

CREATE TABLE IF NOT EXISTS vehicle_expenses (
    vehicle_expense_id BIGINT AUTO_INCREMENT PRIMARY KEY, bus_id BIGINT NOT NULL, depot_id BIGINT, type VARCHAR(30) NOT NULL,
    amount DECIMAL(19,2) NOT NULL, incurred_at TIMESTAMP(6), odometer_km BIGINT, note VARCHAR(255),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_vehicle_expense_bus FOREIGN KEY (bus_id) REFERENCES buses(bus_id), CONSTRAINT fk_vehicle_expense_depot FOREIGN KEY (depot_id) REFERENCES depots(depot_id),
    INDEX idx_vehicle_expense_bus_date(bus_id, incurred_at)
);

CREATE TABLE IF NOT EXISTS bus_documents (
    bus_document_id BIGINT AUTO_INCREMENT PRIMARY KEY, bus_id BIGINT NOT NULL, type VARCHAR(30) NOT NULL, document_number VARCHAR(100) NOT NULL,
    issued_date DATE, expiry_date DATE, file_url VARCHAR(500),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
    CONSTRAINT fk_bus_document_bus FOREIGN KEY (bus_id) REFERENCES buses(bus_id), INDEX idx_bus_document_expiry(expiry_date)
);

INSERT IGNORE INTO permissions(code,module,action,description,active) VALUES
('maintenance.read','maintenance','read','View maintenance records',TRUE),
('maintenance.manage','maintenance','manage','Manage maintenance work orders',TRUE),
('fleet.expense.manage','fleet','expense.manage','Manage vehicle expenses',TRUE);

INSERT IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name IN ('ADMIN','SUPER_ADMIN');
