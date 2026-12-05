CALL add_column_if_missing('routes','code','VARCHAR(30)');
CALL add_column_if_missing('routes','status','VARCHAR(20) DEFAULT ''ACTIVE''');
CALL add_column_if_missing('routes','version_number','INT DEFAULT 1');
CALL add_column_if_missing('routes','effective_from','DATE');
CALL add_column_if_missing('routes','effective_to','DATE');
CALL add_column_if_missing('routes','row_version','BIGINT DEFAULT 0');
CREATE UNIQUE INDEX uk_route_code ON routes(code);

CALL add_column_if_missing('schedules','depot_id','BIGINT');
CALL add_column_if_missing('schedules','boarding_gate','VARCHAR(50)');
CALL add_column_if_missing('schedules','cancellation_reason','VARCHAR(255)');
CALL add_column_if_missing('schedules','version','BIGINT DEFAULT 0');
ALTER TABLE schedules ADD CONSTRAINT fk_schedule_depot FOREIGN KEY (depot_id) REFERENCES depots(depot_id);
CREATE INDEX idx_schedule_bus_time ON schedules(bus_id, departure_time, arrival_time);
CREATE INDEX idx_schedule_depot_status ON schedules(depot_id, status);

CREATE TABLE IF NOT EXISTS stops (
  stop_id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(30) NOT NULL UNIQUE, name VARCHAR(150) NOT NULL, address VARCHAR(255) NOT NULL,
  latitude DECIMAL(10,7), longitude DECIMAL(10,7), status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0
);
CREATE TABLE IF NOT EXISTS route_stops (
  route_stop_id BIGINT AUTO_INCREMENT PRIMARY KEY, route_id BIGINT NOT NULL, stop_id BIGINT NOT NULL, sequence_number INT NOT NULL,
  dwell_minutes INT DEFAULT 0, minutes_from_origin INT DEFAULT 0, pickup_allowed BOOLEAN DEFAULT TRUE, dropoff_allowed BOOLEAN DEFAULT TRUE,
  CONSTRAINT fk_route_stop_route FOREIGN KEY(route_id) REFERENCES routes(route_id), CONSTRAINT fk_route_stop_stop FOREIGN KEY(stop_id) REFERENCES stops(stop_id),
  CONSTRAINT uk_route_stop_sequence UNIQUE(route_id,sequence_number)
);
CREATE TABLE IF NOT EXISTS service_patterns (
  service_pattern_id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(40) NOT NULL UNIQUE, name VARCHAR(150) NOT NULL, route_id BIGINT NOT NULL,
  operating_days VARCHAR(30) NOT NULL, departure_time TIME NOT NULL, effective_from DATE NOT NULL, effective_to DATE NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
  CONSTRAINT fk_service_pattern_route FOREIGN KEY(route_id) REFERENCES routes(route_id)
);
CREATE TABLE IF NOT EXISTS trip_crew_assignments (
  trip_crew_assignment_id BIGINT AUTO_INCREMENT PRIMARY KEY, schedule_id BIGINT NOT NULL, driver_id BIGINT NOT NULL, role VARCHAR(30) NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6), version BIGINT DEFAULT 0,
  CONSTRAINT fk_trip_crew_schedule FOREIGN KEY(schedule_id) REFERENCES schedules(schedule_id), CONSTRAINT fk_trip_crew_driver FOREIGN KEY(driver_id) REFERENCES drivers(driver_id),
  CONSTRAINT uk_trip_crew_role UNIQUE(schedule_id,role), INDEX idx_trip_crew_driver(schedule_id,driver_id)
);

INSERT IGNORE INTO permissions(code,module,action,description,active) VALUES
('route.read','route','read','View stops and routes',TRUE),('route.manage','route','manage','Manage stops and route versions',TRUE),
('trip.read','trip','read','View trips',TRUE),('trip.create','trip','create','Create trips',TRUE),('trip.update','trip','update','Update and dispatch trips',TRUE),('trip.cancel','trip','cancel','Cancel trips',TRUE);
INSERT IGNORE INTO role_permissions(role_id,permission_id)
SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name IN ('ADMIN','SUPER_ADMIN','OPERATIONS_MANAGER','DEPOT_MANAGER','DISPATCHER');
