CALL add_column_if_missing('users','version','BIGINT DEFAULT 0');

CREATE TABLE IF NOT EXISTS customer_profiles (
    customer_profile_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    date_of_birth DATE,
    gender VARCHAR(20),
    address VARCHAR(255),
    blacklisted BOOLEAN NOT NULL DEFAULT FALSE,
    blacklist_reason VARCHAR(500),
    blacklisted_until DATE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT DEFAULT 0,
    CONSTRAINT fk_customer_profile_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    INDEX idx_customer_blacklist (blacklisted, blacklisted_until)
);

CREATE TABLE IF NOT EXISTS customer_notes (
    customer_note_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    content VARCHAR(2000) NOT NULL,
    created_by_user_id BIGINT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_customer_note_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_customer_note_actor FOREIGN KEY (created_by_user_id) REFERENCES users(user_id),
    INDEX idx_customer_note_time (user_id, created_at)
);

CREATE TABLE IF NOT EXISTS customer_tags (
    customer_tag_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    color VARCHAR(20),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS customer_tag_assignments (
    customer_tag_assignment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    customer_tag_id BIGINT NOT NULL,
    assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_customer_tag_assignment UNIQUE (user_id, customer_tag_id),
    CONSTRAINT fk_customer_tag_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_customer_tag FOREIGN KEY (customer_tag_id) REFERENCES customer_tags(customer_tag_id)
);

CREATE TABLE IF NOT EXISTS customer_consents (
    customer_consent_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    consent_type VARCHAR(40) NOT NULL,
    granted BOOLEAN NOT NULL,
    source VARCHAR(50),
    policy_version VARCHAR(40),
    captured_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_customer_consent UNIQUE (user_id, consent_type),
    CONSTRAINT fk_customer_consent_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

INSERT IGNORE INTO customer_profiles(user_id)
SELECT DISTINCT u.user_id FROM users u
LEFT JOIN roles r ON r.role_id=u.role_id
LEFT JOIN user_roles ur ON ur.user_id=u.user_id
LEFT JOIN roles rr ON rr.role_id=ur.role_id
WHERE r.role_name='CUSTOMER' OR rr.role_name='CUSTOMER';

INSERT IGNORE INTO permissions(code,module,action,description,active) VALUES
('customer.read','customer','read','View customer CRM records',TRUE),
('customer.manage','customer','manage','Update customer CRM records',TRUE),
('customer.pii.read','customer','pii.read','View unmasked customer personal data',TRUE),
('customer.export','customer','export','Export customer data',TRUE);

INSERT IGNORE INTO role_permissions(role_id,permission_id)
SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p
WHERE r.role_name IN('ADMIN','SUPER_ADMIN') AND p.module='customer';

INSERT IGNORE INTO role_permissions(role_id,permission_id)
SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p
WHERE r.role_name='CUSTOMER_SUPPORT' AND p.code IN('customer.read','customer.manage','customer.pii.read');

INSERT IGNORE INTO role_permissions(role_id,permission_id)
SELECT r.role_id,p.permission_id FROM roles r CROSS JOIN permissions p
WHERE r.role_name IN('OPERATIONS_MANAGER','DEPOT_MANAGER','AUDITOR') AND p.code='customer.read';

DROP PROCEDURE IF EXISTS add_column_if_missing;
