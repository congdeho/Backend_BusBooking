CREATE TABLE IF NOT EXISTS depots (
    depot_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(30) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10,7),
    longitude DECIMAL(10,7),
    phone VARCHAR(30),
    capacity INT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    archived_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS parking_slots (
    parking_slot_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    depot_id BIGINT NOT NULL,
    slot_code VARCHAR(30) NOT NULL,
    current_bus_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT DEFAULT 0,
    CONSTRAINT uk_parking_slot UNIQUE (depot_id, slot_code),
    CONSTRAINT fk_parking_slot_depot FOREIGN KEY (depot_id) REFERENCES depots(depot_id),
    CONSTRAINT fk_parking_slot_bus FOREIGN KEY (current_bus_id) REFERENCES buses(bus_id)
);

CREATE TABLE IF NOT EXISTS permissions (
    permission_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    module VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_permission_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES roles(role_id),
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES permissions(permission_id)
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_role_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT uk_user_role UNIQUE (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES roles(role_id)
);

CREATE TABLE IF NOT EXISTS staff_profiles (
    staff_profile_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    job_title VARCHAR(100),
    primary_depot_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT DEFAULT 0,
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_staff_primary_depot FOREIGN KEY (primary_depot_id) REFERENCES depots(depot_id)
);

CREATE TABLE IF NOT EXISTS staff_depot_scopes (
    staff_depot_scope_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_profile_id BIGINT NOT NULL,
    depot_id BIGINT NOT NULL,
    CONSTRAINT uk_staff_depot_scope UNIQUE (staff_profile_id, depot_id),
    CONSTRAINT fk_scope_staff FOREIGN KEY (staff_profile_id) REFERENCES staff_profiles(staff_profile_id),
    CONSTRAINT fk_scope_depot FOREIGN KEY (depot_id) REFERENCES depots(depot_id)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    audit_log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    resource_id VARCHAR(80),
    ip_address VARCHAR(45),
    trace_id VARCHAR(120),
    details TEXT,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_audit_actor_time(actor_user_id, occurred_at),
    INDEX idx_audit_resource(resource_type, resource_id)
);

INSERT IGNORE INTO roles(role_name, description) VALUES
('SUPER_ADMIN', 'Full system administration'),
('OPERATIONS_MANAGER', 'Company operations management'),
('DEPOT_MANAGER', 'Depot scoped management'),
('DISPATCHER', 'Trip and crew dispatch'),
('CASHIER', 'Counter sales and cash sessions'),
('ACCOUNTANT', 'Finance and reconciliation'),
('CUSTOMER_SUPPORT', 'Customer support'),
('FLEET_MAINTENANCE', 'Fleet maintenance'),
('AUDITOR', 'Read-only audit access');

INSERT IGNORE INTO permissions(code, module, action, description, active) VALUES
('dashboard.read','dashboard','read','View operational dashboard',TRUE),
('depot.read','depot','read','View depots',TRUE),
('depot.create','depot','create','Create depots',TRUE),
('depot.update','depot','update','Update depots',TRUE),
('depot.archive','depot','archive','Archive depots',TRUE),
('rbac.read','rbac','read','View roles and permissions',TRUE),
('rbac.manage','rbac','manage','Manage roles and permissions',TRUE),
('audit.read','audit','read','View audit logs',TRUE),
('fleet.read','fleet','read','View fleet',TRUE),
('fleet.manage','fleet','manage','Manage fleet',TRUE),
('driver.read','driver','read','View drivers',TRUE),
('driver.manage','driver','manage','Manage drivers',TRUE),
('route.read','route','read','View routes',TRUE),
('route.manage','route','manage','Manage routes',TRUE),
('trip.read','trip','read','View trips',TRUE),
('trip.manage','trip','manage','Manage trips',TRUE),
('booking.read','booking','read','View bookings',TRUE),
('booking.manage','booking','manage','Manage bookings',TRUE),
('ticket.read','ticket','read','View tickets',TRUE),
('ticket.manage','ticket','manage','Manage tickets',TRUE),
('customer.read','customer','read','View customers',TRUE),
('customer.manage','customer','manage','Manage customers',TRUE),
('finance.read','finance','read','View finance',TRUE),
('finance.reconcile','finance','reconcile','Reconcile payments',TRUE),
('ticket.refund','ticket','refund','Approve ticket refunds',TRUE),
('report.export','report','export','Export reports',TRUE);

INSERT IGNORE INTO user_roles(user_id, role_id)
SELECT user_id, role_id FROM users WHERE role_id IS NOT NULL;

INSERT IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r CROSS JOIN permissions p
WHERE r.role_name IN ('ADMIN', 'SUPER_ADMIN');
