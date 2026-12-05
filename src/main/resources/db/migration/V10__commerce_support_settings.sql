ALTER TABLE promotions MODIFY COLUMN discount_value DECIMAL(19,2) NOT NULL;

-- MySQL auto-commits DDL, therefore this migration must remain safe to resume
-- after an interrupted deployment. V3 defines this helper as well, but every
-- migration is expected to be independently replayable from its own boundary.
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

CALL add_column_if_missing('promotions','min_order_amount','DECIMAL(19,2) NOT NULL DEFAULT 0');
CALL add_column_if_missing('promotions','total_quota','INT NULL');
CALL add_column_if_missing('promotions','per_customer_quota','INT NULL');
CALL add_column_if_missing('promotions','used_count','INT NOT NULL DEFAULT 0');
CALL add_column_if_missing('promotions','archived','BOOLEAN NOT NULL DEFAULT FALSE');
CALL add_column_if_missing('promotions','version','BIGINT NOT NULL DEFAULT 0');

ALTER TABLE bookings MODIFY COLUMN total_amount DECIMAL(19,2) NOT NULL DEFAULT 0;
ALTER TABLE bookings MODIFY COLUMN discount_amount DECIMAL(19,2) NOT NULL DEFAULT 0;
ALTER TABLE bookings MODIFY COLUMN final_amount DECIMAL(19,2) NOT NULL DEFAULT 0;
ALTER TABLE payments MODIFY COLUMN amount DECIMAL(19,2) NOT NULL;
ALTER TABLE tickets MODIFY COLUMN price DECIMAL(19,2) NULL;
ALTER TABLE invoices MODIFY COLUMN tax DECIMAL(19,2) NOT NULL DEFAULT 0;
ALTER TABLE invoices MODIFY COLUMN total DECIMAL(19,2) NULL;

CREATE TABLE IF NOT EXISTS refunds (
    refund_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',
    requested_by_user_id BIGINT NULL,
    decided_by_user_id BIGINT NULL,
    decision_note VARCHAR(500) NULL,
    requested_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    decided_at TIMESTAMP(6) NULL,
    completed_at TIMESTAMP(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_refund_payment FOREIGN KEY (payment_id) REFERENCES payments(payment_id),
    INDEX idx_refund_payment_status (payment_id, status),
    INDEX idx_refund_status_requested (status, requested_at)
);

CREATE TABLE IF NOT EXISTS support_cases (
    support_case_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_code VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    assigned_to_user_id BIGINT NULL,
    subject VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    due_at TIMESTAMP(6) NULL,
    resolved_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_support_customer FOREIGN KEY (customer_id) REFERENCES users(user_id),
    CONSTRAINT fk_support_assignee FOREIGN KEY (assigned_to_user_id) REFERENCES users(user_id),
    INDEX idx_support_status_priority (status, priority),
    INDEX idx_support_customer (customer_id, created_at)
);

CREATE TABLE IF NOT EXISTS support_case_comments (
    support_case_comment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    support_case_id BIGINT NOT NULL,
    author_user_id BIGINT NULL,
    content TEXT NOT NULL,
    internal_note BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_support_comment_case FOREIGN KEY (support_case_id) REFERENCES support_cases(support_case_id),
    CONSTRAINT fk_support_comment_author FOREIGN KEY (author_user_id) REFERENCES users(user_id),
    INDEX idx_support_comment_case (support_case_id, created_at)
);

CREATE TABLE IF NOT EXISTS system_settings (
    setting_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(120) NOT NULL UNIQUE,
    setting_value VARCHAR(2000) NOT NULL,
    category VARCHAR(60) NOT NULL,
    description VARCHAR(500) NULL,
    is_sensitive BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_by_user_id BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_setting_updater FOREIGN KEY (updated_by_user_id) REFERENCES users(user_id),
    INDEX idx_setting_category (category, setting_key)
);

INSERT IGNORE INTO permissions(code, module, action, description, active) VALUES
('promotion.read','promotion','read','View fare and promotion rules',TRUE),
('promotion.manage','promotion','manage','Manage promotion rules',TRUE),
('finance.refund','finance','refund','Request and process refunds',TRUE),
('support.read','support','read','View customer support cases',TRUE),
('support.manage','support','manage','Manage customer support cases',TRUE),
('report.read','report','read','View operational and financial reports',TRUE),
('settings.read','settings','read','View system settings',TRUE),
('settings.manage','settings','manage','Manage system settings',TRUE);

INSERT IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r CROSS JOIN permissions p
WHERE r.role_name IN ('ADMIN', 'SUPER_ADMIN');

INSERT IGNORE INTO system_settings(setting_key, setting_value, category, description, is_sensitive) VALUES
('company.name','BusBooking','GENERAL','Tên hãng xe hiển thị trên hệ thống',FALSE),
('company.timezone','Asia/Ho_Chi_Minh','GENERAL','Múi giờ vận hành',FALSE),
('booking.seatHoldMinutes','10','BOOKING','Thời gian giữ ghế mặc định',FALSE),
('refund.approvalThreshold','1000000','FINANCE','Ngưỡng hoàn tiền cần phê duyệt',FALSE),
('notification.senderEmail','noreply@busbooking.local','NOTIFICATION','Địa chỉ email gửi thông báo',FALSE);
