-- Additive baseline: existing installations keep their tables; fresh installations get the legacy-compatible core.
CREATE TABLE IF NOT EXISTS roles (
    role_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150),
    email VARCHAR(190) NOT NULL UNIQUE,
    password VARCHAR(255),
    phone VARCHAR(30),
    role_id BIGINT,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(role_id)
);

CREATE TABLE IF NOT EXISTS drivers (
    driver_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    license_number VARCHAR(80),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at DATETIME(6)
);

CREATE TABLE IF NOT EXISTS buses (
    bus_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    license_plate VARCHAR(30) NOT NULL UNIQUE,
    bus_type VARCHAR(100),
    total_seats INT NOT NULL,
    driver_id BIGINT,
    status VARCHAR(30) NOT NULL,
    CONSTRAINT fk_buses_driver FOREIGN KEY (driver_id) REFERENCES drivers(driver_id)
);

CREATE TABLE IF NOT EXISTS routes (
    route_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    start_point VARCHAR(150) NOT NULL,
    end_point VARCHAR(150) NOT NULL,
    distance_km DOUBLE,
    base_price DOUBLE NOT NULL,
    estimated_time VARCHAR(80)
);

CREATE TABLE IF NOT EXISTS schedules (
    schedule_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    route_id BIGINT NOT NULL,
    bus_id BIGINT NOT NULL,
    departure_time DATETIME(6),
    arrival_time DATETIME(6),
    available_seats INT,
    status VARCHAR(30) DEFAULT 'SCHEDULED',
    CONSTRAINT fk_schedules_route FOREIGN KEY (route_id) REFERENCES routes(route_id),
    CONSTRAINT fk_schedules_bus FOREIGN KEY (bus_id) REFERENCES buses(bus_id)
);

CREATE TABLE IF NOT EXISTS seats (
    seat_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bus_id BIGINT NOT NULL,
    seat_number VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT uk_seat_bus_number UNIQUE (bus_id, seat_number),
    CONSTRAINT fk_seats_bus FOREIGN KEY (bus_id) REFERENCES buses(bus_id)
);

CREATE TABLE IF NOT EXISTS promotions (
    promotion_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    discount_type VARCHAR(20) NOT NULL,
    discount_value DOUBLE NOT NULL,
    start_date DATETIME(6),
    end_date DATETIME(6),
    status VARCHAR(20) DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS bookings (
    booking_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    schedule_id BIGINT NOT NULL,
    promotion_id BIGINT,
    booking_date DATETIME(6) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    total_amount DOUBLE NOT NULL DEFAULT 0,
    discount_amount DOUBLE NOT NULL DEFAULT 0,
    final_amount DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_bookings_schedule FOREIGN KEY (schedule_id) REFERENCES schedules(schedule_id),
    CONSTRAINT fk_bookings_promotion FOREIGN KEY (promotion_id) REFERENCES promotions(promotion_id)
);

CREATE TABLE IF NOT EXISTS booking_seats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    seat_id BIGINT NOT NULL,
    CONSTRAINT uk_booking_seat UNIQUE (booking_id, seat_id),
    CONSTRAINT fk_booking_seats_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
    CONSTRAINT fk_booking_seats_seat FOREIGN KEY (seat_id) REFERENCES seats(seat_id)
);

CREATE TABLE IF NOT EXISTS payments (
    payment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    method VARCHAR(20) NOT NULL,
    transaction_id VARCHAR(100),
    amount DOUBLE NOT NULL,
    payment_time DATETIME(6),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id)
);

CREATE TABLE IF NOT EXISTS tickets (
    ticket_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    seat_id BIGINT NOT NULL,
    price DOUBLE,
    qr_code LONGTEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'BOOKED',
    CONSTRAINT fk_tickets_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
    CONSTRAINT fk_tickets_seat FOREIGN KEY (seat_id) REFERENCES seats(seat_id)
);

CREATE TABLE IF NOT EXISTS invoices (
    invoice_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    issued_date DATETIME(6),
    tax DOUBLE DEFAULT 0,
    total DOUBLE,
    invoice_number VARCHAR(100),
    CONSTRAINT fk_invoices_payment FOREIGN KEY (payment_id) REFERENCES payments(payment_id)
);

CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    message TEXT,
    type VARCHAR(20) DEFAULT 'EMAIL',
    sent_at DATETIME(6),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS price_type_multipliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    match_regex VARCHAR(255) NOT NULL,
    multiplier DOUBLE NOT NULL,
    description VARCHAR(255),
    active BOOLEAN DEFAULT TRUE,
    priority INT DEFAULT 0
);

INSERT IGNORE INTO roles(role_name, description) VALUES
('ADMIN', 'Legacy administrator'),
('CUSTOMER', 'Customer'),
('STAFF', 'Legacy staff');
