-- BusBooking fixtures for the admin console and customer client.
-- Apply after Flyway V15 on a disposable MySQL 8.4 database.
SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- Keep a second import from resetting trips, seats or payments used in manual tests.
CREATE TEMPORARY TABLE demo_seed_guard (
    existing_bookings INT CONSTRAINT use_a_fresh_demo_database CHECK (existing_bookings = 0)
);
INSERT INTO demo_seed_guard
SELECT COUNT(*) FROM bookings WHERE booking_code LIKE 'DEMO-BK-%';
DROP TEMPORARY TABLE demo_seed_guard;

START TRANSACTION;

-- Roles, admin and customers. Passwords: admin123 / demo1234 (BCrypt only).
INSERT INTO roles(role_name,description) VALUES
('ADMIN','Demo administrator'),('CUSTOMER','Customer')
ON DUPLICATE KEY UPDATE description=VALUES(description);

SET @admin_role=(SELECT role_id FROM roles WHERE role_name='ADMIN');
SET @customer_role=(SELECT role_id FROM roles WHERE role_name='CUSTOMER');
INSERT INTO users(full_name,email,password,phone,role_id,status,version) VALUES
('Demo Administrator','admin@busbooking.local','$2y$10$uvKcTWYRC0U8.PLKMbSu8ed43TLN1aYWindbo6sEliUJvdBW8w3Au','0900000000',@admin_role,'ACTIVE',0),
('Nguyễn Lan Anh','lan.anh@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0901234567',@customer_role,'ACTIVE',0),
('Trần Quốc Minh','minh.tran@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0912345678',@customer_role,'INACTIVE',0),
('Lê Gia Hoàng','hoang.le@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0987654321',@customer_role,'ACTIVE',0),
('Phạm Thu Hà','thu.ha@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0938111222',@customer_role,'ACTIVE',0),
('Võ Minh Khang','khang.vo@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0977333444',@customer_role,'ACTIVE',0)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name),phone=VALUES(phone),role_id=VALUES(role_id),status=VALUES(status);
INSERT IGNORE INTO user_roles(user_id,role_id) SELECT user_id,role_id FROM users WHERE email IN('admin@busbooking.local','lan.anh@example.com','minh.tran@example.com','hoang.le@example.com','thu.ha@example.com','khang.vo@example.com');
INSERT IGNORE INTO role_permissions(role_id,permission_id) SELECT @admin_role,permission_id FROM permissions WHERE active=TRUE;

-- Depots, fleet and parking.
INSERT INTO depots(code,name,type,address,latitude,longitude,phone,capacity,status,version) VALUES
('DEMO-SGN','Chi nhánh Sài Gòn','TERMINAL','395 Kinh Dương Vương, Bình Tân, TP.HCM',10.7412000,106.6183000,'02837618888',60,'ACTIVE',0),
('DEMO-DLT','Chi nhánh Đà Lạt','TERMINAL','01 Tô Hiến Thành, Đà Lạt',11.9265000,108.4458000,'02633585858',35,'ACTIVE',0),
('DEMO-CTO','Bãi xe Cần Thơ','PARKING_YARD','91B Nguyễn Văn Linh, Cần Thơ',10.0171000,105.7589000,'02923777777',30,'ACTIVE',0)
ON DUPLICATE KEY UPDATE name=VALUES(name),address=VALUES(address),status='ACTIVE';
SET @sgn=(SELECT depot_id FROM depots WHERE code='DEMO-SGN');
SET @dlt=(SELECT depot_id FROM depots WHERE code='DEMO-DLT');
SET @cto=(SELECT depot_id FROM depots WHERE code='DEMO-CTO');

INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Nguyễn Văn Hùng','0908000001','DEMO-B2-001','E',DATE_ADD(CURRENT_DATE,INTERVAL 420 DAY),'hung.driver@demo.local',@sgn,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-001');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Trần Đức Long','0908000002','DEMO-B2-002','E',DATE_ADD(CURRENT_DATE,INTERVAL 240 DAY),'long.driver@demo.local',@sgn,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-002');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Lê Quốc Bảo','0908000003','DEMO-B2-003','E',DATE_ADD(CURRENT_DATE,INTERVAL 35 DAY),'bao.driver@demo.local',@dlt,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-003');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Phạm Hoàng Nam','0908000004','DEMO-B2-004','E',DATE_ADD(CURRENT_DATE,INTERVAL 500 DAY),'nam.driver@demo.local',@cto,'ON_LEAVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-004');
UPDATE drivers SET license_expiry=CASE license_number WHEN 'DEMO-B2-003' THEN DATE_ADD(CURRENT_DATE,INTERVAL 35 DAY) ELSE license_expiry END,
primary_depot_id=CASE WHEN license_number IN('DEMO-B2-001','DEMO-B2-002') THEN @sgn WHEN license_number='DEMO-B2-003' THEN @dlt ELSE @cto END
WHERE license_number LIKE 'DEMO-%';
SET @drv1=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-001');
SET @drv2=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-002');
SET @drv3=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-003');

INSERT INTO buses(license_plate,bus_type,total_seats,driver_id,status,manufacturer,model_name,manufacture_year,current_depot_id,odometer_km,registration_expiry,inspection_expiry,insurance_expiry,version) VALUES
('51B-DEMO1','Limousine 16 chỗ',16,@drv1,'ACTIVE','Thaco','Mobihome',2023,@sgn,86500,DATE_ADD(CURRENT_DATE,INTERVAL 500 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 160 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 290 DAY),0),
('51B-DEMO2','Limousine 16 chỗ',16,@drv2,'ACTIVE','Hyundai','Solati',2022,@sgn,124300,DATE_ADD(CURRENT_DATE,INTERVAL 380 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 80 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 210 DAY),0),
('49B-DEMO3','Limousine 16 chỗ',16,@drv3,'ACTIVE','Ford','Transit',2024,@dlt,45200,DATE_ADD(CURRENT_DATE,INTERVAL 600 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 240 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 360 DAY),0),
('65B-DEMO4','Limousine 16 chỗ',16,NULL,'MAINTENANCE','Thaco','Mobihome',2021,@cto,198400,DATE_ADD(CURRENT_DATE,INTERVAL 190 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 20 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 95 DAY),0)
ON DUPLICATE KEY UPDATE driver_id=VALUES(driver_id),status=VALUES(status),current_depot_id=VALUES(current_depot_id),odometer_km=VALUES(odometer_km),inspection_expiry=VALUES(inspection_expiry);
SET @bus1=(SELECT bus_id FROM buses WHERE license_plate='51B-DEMO1');
SET @bus2=(SELECT bus_id FROM buses WHERE license_plate='51B-DEMO2');
SET @bus3=(SELECT bus_id FROM buses WHERE license_plate='49B-DEMO3');
SET @bus4=(SELECT bus_id FROM buses WHERE license_plate='65B-DEMO4');

CREATE TEMPORARY TABLE demo_seat_numbers(seat_number VARCHAR(10) PRIMARY KEY);
INSERT INTO demo_seat_numbers VALUES ('A01'),('A02'),('A03'),('A04'),('B01'),('B02'),('B03'),('B04'),('C01'),('C02'),('C03'),('C04'),('D01'),('D02'),('D03'),('D04');
INSERT IGNORE INTO seats(bus_id,seat_number,status) SELECT b.bus_id,s.seat_number,'ACTIVE' FROM buses b CROSS JOIN demo_seat_numbers s WHERE b.license_plate IN('51B-DEMO1','51B-DEMO2','49B-DEMO3','65B-DEMO4');
DROP TEMPORARY TABLE demo_seat_numbers;

INSERT INTO parking_slots(depot_id,slot_code,current_bus_id,status,version) VALUES
(@sgn,'DEMO-A01',@bus1,'OCCUPIED',0),(@sgn,'DEMO-A02',@bus2,'OCCUPIED',0),(@sgn,'DEMO-A03',NULL,'AVAILABLE',0),
(@dlt,'DEMO-B01',@bus3,'OCCUPIED',0),(@dlt,'DEMO-B02',NULL,'AVAILABLE',0),(@cto,'DEMO-C01',@bus4,'MAINTENANCE',0)
ON DUPLICATE KEY UPDATE current_bus_id=VALUES(current_bus_id),status=VALUES(status);

-- Stops, routes, service patterns and rolling trips.
INSERT INTO stops(code,name,address,latitude,longitude,status,version) VALUES
('DEMO-SGN-BXMĐ','Bến xe Miền Đông mới','501 Hoàng Hữu Nam, Thủ Đức',10.8791000,106.8147000,'ACTIVE',0),
('DEMO-DLT-BX','Bến xe liên tỉnh Đà Lạt','01 Tô Hiến Thành, Đà Lạt',11.9265000,108.4458000,'ACTIVE',0),
('DEMO-CTO-BX','Bến xe Trung tâm Cần Thơ','91B Nguyễn Văn Linh, Cần Thơ',10.0171000,105.7589000,'ACTIVE',0),
('DEMO-BLO-01','Trạm Bảo Lộc','Trần Phú, Bảo Lộc',11.5480000,107.8075000,'ACTIVE',0),
('DEMO-TG-01','Trạm Mỹ Tho','Quốc lộ 1A, Mỹ Tho',10.3600000,106.3600000,'ACTIVE',0)
ON DUPLICATE KEY UPDATE name=VALUES(name),address=VALUES(address),status='ACTIVE';
INSERT INTO routes(code,start_point,end_point,distance_km,base_price,estimated_time,status,version_number,effective_from,row_version) VALUES
('DEMO-SGN-DLT','TP.HCM','Đà Lạt',310,320000,'06:30','ACTIVE',1,CURRENT_DATE,0),
('DEMO-DLT-SGN','Đà Lạt','TP.HCM',310,320000,'06:30','ACTIVE',1,CURRENT_DATE,0),
('DEMO-SGN-CTO','TP.HCM','Cần Thơ',170,180000,'03:30','ACTIVE',1,CURRENT_DATE,0),
('REV-DEMO-SGN-CTO','Cần Thơ','TP.HCM',170,180000,'03:30','ACTIVE',1,CURRENT_DATE,0)
ON DUPLICATE KEY UPDATE base_price=VALUES(base_price),distance_km=VALUES(distance_km),status='ACTIVE';
SET @r1=(SELECT route_id FROM routes WHERE code='DEMO-SGN-DLT');
SET @r2=(SELECT route_id FROM routes WHERE code='DEMO-DLT-SGN');
SET @r3=(SELECT route_id FROM routes WHERE code='DEMO-SGN-CTO');
SET @r3_return=(SELECT route_id FROM routes WHERE code='REV-DEMO-SGN-CTO');
SET @st_sgn=(SELECT stop_id FROM stops WHERE code='DEMO-SGN-BXMĐ');
SET @st_dlt=(SELECT stop_id FROM stops WHERE code='DEMO-DLT-BX');
SET @st_cto=(SELECT stop_id FROM stops WHERE code='DEMO-CTO-BX');
SET @st_blo=(SELECT stop_id FROM stops WHERE code='DEMO-BLO-01');
SET @st_tg=(SELECT stop_id FROM stops WHERE code='DEMO-TG-01');
INSERT IGNORE INTO route_stops(route_id,stop_id,sequence_number,dwell_minutes,minutes_from_origin,pickup_allowed,dropoff_allowed) VALUES
(@r1,@st_sgn,1,15,0,TRUE,FALSE),(@r1,@st_blo,2,15,240,TRUE,TRUE),(@r1,@st_dlt,3,10,390,FALSE,TRUE),
(@r2,@st_dlt,1,15,0,TRUE,FALSE),(@r2,@st_blo,2,15,150,TRUE,TRUE),(@r2,@st_sgn,3,10,390,FALSE,TRUE),
(@r3,@st_sgn,1,15,0,TRUE,FALSE),(@r3,@st_tg,2,10,120,TRUE,TRUE),(@r3,@st_cto,3,10,210,FALSE,TRUE),
(@r3_return,@st_cto,1,15,0,TRUE,FALSE),(@r3_return,@st_tg,2,10,90,TRUE,TRUE),(@r3_return,@st_sgn,3,10,210,FALSE,TRUE);
INSERT INTO service_patterns(code,name,route_id,operating_days,departure_time,effective_from,effective_to,active,version) VALUES
('DEMO-SP-SGN-DLT-AM','Sài Gòn - Đà Lạt buổi sáng',@r1,'MON,TUE,WED,THU,FRI,SAT,SUN','08:00:00',CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 180 DAY),TRUE,0),
('DEMO-SP-DLT-SGN-PM','Đà Lạt - Sài Gòn buổi tối',@r2,'MON,TUE,WED,THU,FRI,SAT,SUN','22:00:00',CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 180 DAY),TRUE,0)
ON DUPLICATE KEY UPDATE effective_from=VALUES(effective_from),effective_to=VALUES(effective_to),active=TRUE;

-- Stable trip IDs by unique synthetic times are not available in the legacy schema, so reuse trips identified by gate.
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r1,@bus1,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 8 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 14 HOUR)+INTERVAL 30 MINUTE,13,'OPEN_FOR_SALE',@sgn,'DEMO-GATE-01',0
WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-01');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r2,@bus3,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 22 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 4 HOUR)+INTERVAL 30 MINUTE,15,'OPEN_FOR_SALE',@dlt,'DEMO-GATE-02',0
WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-02');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r3,@bus2,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 7 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 10 HOUR)+INTERVAL 30 MINUTE,16,'OPEN_FOR_SALE',@sgn,'DEMO-GATE-03',0
WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-03');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r1,@bus1,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY)+INTERVAL 6 HOUR+INTERVAL 30 MINUTE,15,'ARRIVED',@sgn,'DEMO-HISTORY-01',0
WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-HISTORY-01');
UPDATE schedules SET route_id=@r1,bus_id=@bus1,departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 8 HOUR),arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 14 HOUR)+INTERVAL 30 MINUTE,status='OPEN_FOR_SALE',depot_id=@sgn,available_seats=13 WHERE boarding_gate='DEMO-GATE-01';
UPDATE schedules SET route_id=@r2,bus_id=@bus3,departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 22 HOUR),arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 4 HOUR)+INTERVAL 30 MINUTE,status='OPEN_FOR_SALE',depot_id=@dlt,available_seats=15 WHERE boarding_gate='DEMO-GATE-02';
UPDATE schedules SET route_id=@r3,bus_id=@bus2,departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 7 HOUR),arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 10 HOUR)+INTERVAL 30 MINUTE,status='OPEN_FOR_SALE',depot_id=@sgn,available_seats=16 WHERE boarding_gate='DEMO-GATE-03';
SET @trip1=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-01');
SET @trip2=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-02');
SET @trip3=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-03');
SET @trip_old=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-HISTORY-01');
INSERT IGNORE INTO trip_crew_assignments(schedule_id,driver_id,role) VALUES(@trip1,@drv1,'PRIMARY_DRIVER'),(@trip1,@drv2,'SECONDARY_DRIVER'),(@trip2,@drv3,'PRIMARY_DRIVER'),(@trip3,@drv2,'PRIMARY_DRIVER');
INSERT INTO driver_shifts(driver_id,depot_id,starts_at,ends_at,status,note,version)
SELECT @drv1,@sgn,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 7 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 16 HOUR),'CONFIRMED','DEMO trip shift',0
WHERE NOT EXISTS(SELECT 1 FROM driver_shifts WHERE driver_id=@drv1 AND note='DEMO trip shift');

-- Fleet maintenance and costs.
INSERT INTO vendors(name,phone,email,address,active,version)
SELECT 'DEMO Garage Thành Công','0909000111','garage@demo.local','Cần Thơ',TRUE,0 WHERE NOT EXISTS(SELECT 1 FROM vendors WHERE name='DEMO Garage Thành Công');
SET @vendor=(SELECT MIN(vendor_id) FROM vendors WHERE name='DEMO Garage Thành Công');
INSERT INTO maintenance_work_orders(code,bus_id,vendor_id,type,status,description,scheduled_at,started_at,odometer_km,total_cost,version) VALUES
('DEMO-WO-001',@bus4,@vendor,'REPAIR','IN_PROGRESS','Thay bố thắng và kiểm tra hệ thống phanh',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),198400,8500000,0),
('DEMO-WO-002',@bus2,@vendor,'PERIODIC','SCHEDULED','Bảo dưỡng định kỳ 125.000 km',DATE_ADD(UTC_TIMESTAMP(),INTERVAL 7 DAY),NULL,124300,3200000,0)
ON DUPLICATE KEY UPDATE status=VALUES(status),scheduled_at=VALUES(scheduled_at),total_cost=VALUES(total_cost);
SET @wo1=(SELECT work_order_id FROM maintenance_work_orders WHERE code='DEMO-WO-001');
INSERT INTO maintenance_items(work_order_id,description,quantity,unit_cost,total_cost)
SELECT @wo1,'Bố thắng trước',2,2500000,5000000 WHERE NOT EXISTS(SELECT 1 FROM maintenance_items WHERE work_order_id=@wo1 AND description='Bố thắng trước');
INSERT INTO maintenance_items(work_order_id,description,quantity,unit_cost,total_cost)
SELECT @wo1,'Công sửa chữa và kiểm tra',1,3500000,3500000 WHERE NOT EXISTS(SELECT 1 FROM maintenance_items WHERE work_order_id=@wo1 AND description='Công sửa chữa và kiểm tra');
INSERT INTO vehicle_expenses(bus_id,depot_id,type,amount,incurred_at,odometer_km,note,version)
SELECT @bus1,@sgn,'FUEL',2450000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),86450,'DEMO fuel expense',0 WHERE NOT EXISTS(SELECT 1 FROM vehicle_expenses WHERE note='DEMO fuel expense');

-- Customer CRM.
SET @admin=(SELECT user_id FROM users WHERE email='admin@busbooking.local');
SET @u1=(SELECT user_id FROM users WHERE email='lan.anh@example.com');
SET @u2=(SELECT user_id FROM users WHERE email='minh.tran@example.com');
SET @u3=(SELECT user_id FROM users WHERE email='hoang.le@example.com');
SET @u4=(SELECT user_id FROM users WHERE email='thu.ha@example.com');
SET @u5=(SELECT user_id FROM users WHERE email='khang.vo@example.com');
INSERT INTO customer_profiles(user_id,date_of_birth,gender,address,blacklisted,blacklist_reason,blacklisted_until,version) VALUES
(@u1,'1993-04-12','FEMALE','Quận 3, TP.HCM',FALSE,NULL,NULL,0),(@u2,'1988-09-23','MALE','Thủ Đức, TP.HCM',TRUE,'Nhiều lần đặt vé không thanh toán',DATE_ADD(CURRENT_DATE,INTERVAL 30 DAY),0),
(@u3,'1997-01-08','MALE','Biên Hòa, Đồng Nai',FALSE,NULL,NULL,0),(@u4,'1991-12-19','FEMALE','Ninh Kiều, Cần Thơ',FALSE,NULL,NULL,0),(@u5,'1995-06-21','MALE','Bình Thạnh, TP.HCM',FALSE,NULL,NULL,0)
ON DUPLICATE KEY UPDATE address=VALUES(address),blacklisted=VALUES(blacklisted),blacklist_reason=VALUES(blacklist_reason),blacklisted_until=VALUES(blacklisted_until);
INSERT INTO customer_tags(code,name,color,active) VALUES('DEMO-VIP','Khách VIP','#722ed1',TRUE),('DEMO-FREQUENT','Đi thường xuyên','#1677ff',TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name),color=VALUES(color),active=TRUE;
SET @tag_vip=(SELECT customer_tag_id FROM customer_tags WHERE code='DEMO-VIP');
SET @tag_freq=(SELECT customer_tag_id FROM customer_tags WHERE code='DEMO-FREQUENT');
INSERT IGNORE INTO customer_tag_assignments(user_id,customer_tag_id) VALUES(@u1,@tag_vip),(@u1,@tag_freq),(@u3,@tag_freq);
INSERT INTO customer_notes(user_id,content,created_by_user_id)
SELECT @u1,'DEMO: Khách thường chọn ghế đầu và cần nhắc trước giờ khởi hành.',@admin WHERE NOT EXISTS(SELECT 1 FROM customer_notes WHERE user_id=@u1 AND content LIKE 'DEMO:%');
INSERT INTO customer_consents(user_id,consent_type,granted,source,policy_version,captured_at) VALUES
(@u1,'MARKETING_EMAIL',TRUE,'DEMO','v1',UTC_TIMESTAMP()),(@u1,'PRIVACY',TRUE,'WEB','v1',UTC_TIMESTAMP()),(@u3,'MARKETING_EMAIL',FALSE,'CALL_CENTER','v1',UTC_TIMESTAMP())
ON DUPLICATE KEY UPDATE granted=VALUES(granted),source=VALUES(source),captured_at=VALUES(captured_at);

-- Promotions, bookings, seat ownership, payments, tickets and invoices.
INSERT INTO promotions(code,description,discount_type,discount_value,start_date,end_date,status) VALUES
('DEMO10','Giảm 10% cho dữ liệu demo','PERCENT',10,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 30 DAY),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 90 DAY),'ACTIVE'),
('DEMO50K','Giảm 50.000đ tuyến demo','AMOUNT',50000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 10 DAY),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 60 DAY),'ACTIVE')
ON DUPLICATE KEY UPDATE description=VALUES(description),start_date=VALUES(start_date),end_date=VALUES(end_date),status='ACTIVE';
SET @promo=(SELECT promotion_id FROM promotions WHERE code='DEMO10');
INSERT INTO bookings(booking_code,user_id,schedule_id,promotion_id,booking_date,status,total_amount,discount_amount,final_amount,sales_channel,version) VALUES
('DEMO-BK-001',@u1,@trip1,@promo,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'CONFIRMED',640000,64000,576000,'WEB',0),
('DEMO-BK-002',@u3,@trip2,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'CONFIRMED',320000,0,320000,'COUNTER',0),
('DEMO-BK-003',@u4,@trip1,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 30 MINUTE),'PENDING',320000,0,320000,'MOBILE',0),
('DEMO-BK-004',@u5,@trip_old,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'COMPLETED',320000,0,320000,'WEB',0),
('DEMO-BK-005',@u2,@trip3,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),'EXPIRED',180000,0,180000,'PHONE',0)
ON DUPLICATE KEY UPDATE user_id=VALUES(user_id),schedule_id=VALUES(schedule_id),status=VALUES(status),final_amount=VALUES(final_amount),sales_channel=VALUES(sales_channel);
SET @bk1=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-001');
SET @bk2=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-002');
SET @bk3=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-003');
SET @bk4=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-004');
SET @s1a=(SELECT seat_id FROM seats WHERE bus_id=@bus1 AND seat_number='A01');
SET @s1b=(SELECT seat_id FROM seats WHERE bus_id=@bus1 AND seat_number='A02');
SET @s1c=(SELECT seat_id FROM seats WHERE bus_id=@bus1 AND seat_number='A03');
SET @s2a=(SELECT seat_id FROM seats WHERE bus_id=@bus3 AND seat_number='B01');
SET @sold=(SELECT seat_id FROM seats WHERE bus_id=@bus1 AND seat_number='C01');
INSERT IGNORE INTO booking_seats(booking_id,seat_id) VALUES(@bk1,@s1a),(@bk1,@s1b),(@bk2,@s2a),(@bk3,@s1c),(@bk4,@sold);

INSERT IGNORE INTO trip_seat_inventory(schedule_id,seat_id,status,price_snapshot)
SELECT sch.schedule_id,s.seat_id,'AVAILABLE',CAST(r.base_price AS DECIMAL(19,2)) FROM schedules sch JOIN seats s ON s.bus_id=sch.bus_id JOIN routes r ON r.route_id=sch.route_id
WHERE sch.schedule_id IN(@trip1,@trip2,@trip3,@trip_old);
UPDATE trip_seat_inventory SET status='AVAILABLE',booking_id=NULL,hold_token=NULL,hold_expires_at=NULL WHERE schedule_id IN(@trip1,@trip2,@trip3,@trip_old) AND booking_id IN(@bk1,@bk2,@bk3,@bk4);
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk1 WHERE schedule_id=@trip1 AND seat_id IN(@s1a,@s1b);
UPDATE trip_seat_inventory SET status='HELD',booking_id=@bk3,hold_token='DEMO-HOLD-003',hold_expires_at=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 30 MINUTE) WHERE schedule_id=@trip1 AND seat_id=@s1c;
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk2 WHERE schedule_id=@trip2 AND seat_id=@s2a;
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk4 WHERE schedule_id=@trip_old AND seat_id=@sold;
SET @inv_hold=(SELECT inventory_id FROM trip_seat_inventory WHERE schedule_id=@trip1 AND seat_id=@s1c);
INSERT INTO seat_holds(hold_token,inventory_id,booking_id,expires_at,released,version) VALUES('DEMO-HOLD-003',@inv_hold,@bk3,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 30 MINUTE),FALSE,0)
ON DUPLICATE KEY UPDATE inventory_id=VALUES(inventory_id),booking_id=VALUES(booking_id),expires_at=VALUES(expires_at),released=FALSE;

INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk1,'VNPAY','DEMO-VNPAY-001',576000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-001');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk2,'CASH','DEMO-CASH-002',320000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CASH-002');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk3,'VNPAY','DEMO-VNPAY-003',320000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 20 MINUTE),'PENDING' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-003');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk4,'CARD','DEMO-CARD-004',320000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CARD-004');
SET @pay1=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-VNPAY-001');
SET @pay2=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CASH-002');
SET @pay4=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CARD-004');
INSERT INTO tickets(ticket_code,booking_id,seat_id,price,qr_code,qr_payload,qr_nonce,issued_at,status,version) VALUES
('DEMO-TK-001-A01',@bk1,@s1a,288000,NULL,NULL,'DEMO-NONCE-001-A01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'ISSUED',0),
('DEMO-TK-001-A02',@bk1,@s1b,288000,NULL,NULL,'DEMO-NONCE-001-A02',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'ISSUED',0),
('DEMO-TK-002-B01',@bk2,@s2a,320000,NULL,NULL,'DEMO-NONCE-002-B01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'CHECKED_IN',0),
('DEMO-TK-004-C01',@bk4,@sold,320000,NULL,NULL,'DEMO-NONCE-004-C01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'USED',0)
ON DUPLICATE KEY UPDATE booking_id=VALUES(booking_id),seat_id=VALUES(seat_id),price=VALUES(price),status=VALUES(status);
SET @tk2=(SELECT ticket_id FROM tickets WHERE ticket_code='DEMO-TK-002-B01');
SET @tk4=(SELECT ticket_id FROM tickets WHERE ticket_code='DEMO-TK-004-C01');
INSERT INTO ticket_events(ticket_id,event_type,from_status,to_status,actor_user_id,device_id,details,occurred_at)
SELECT @tk2,'CHECK_IN','ISSUED','CHECKED_IN',@admin,'DEMO-SCANNER','Demo check-in',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 HOUR) WHERE NOT EXISTS(SELECT 1 FROM ticket_events WHERE ticket_id=@tk2 AND device_id='DEMO-SCANNER');
INSERT IGNORE INTO check_in_records(ticket_id,idempotency_key,action,result_status,device_id,actor_user_id,scanned_at) VALUES(@tk2,'DEMO-CHECKIN-002','CHECK_IN','CHECKED_IN','DEMO-SCANNER',@admin,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 HOUR));
INSERT INTO ticket_events(ticket_id,event_type,from_status,to_status,actor_user_id,device_id,details,occurred_at)
SELECT @tk4,'USED','BOARDED','USED',@admin,'DEMO-SCANNER','Completed historical trip',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY) WHERE NOT EXISTS(SELECT 1 FROM ticket_events WHERE ticket_id=@tk4 AND event_type='USED');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay1,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),0,576000,'DEMO-INV-001' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-001');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay2,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),0,320000,'DEMO-INV-002' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-002');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay4,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),0,320000,'DEMO-INV-004' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-004');
INSERT INTO booking_history(booking_id,from_status,to_status,reason,actor_user_id,occurred_at)
SELECT @bk1,'PENDING','CONFIRMED','DEMO payment confirmed',@admin,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY) WHERE NOT EXISTS(SELECT 1 FROM booking_history WHERE booking_id=@bk1 AND reason='DEMO payment confirmed');
INSERT INTO booking_history(booking_id,from_status,to_status,reason,actor_user_id,occurred_at)
SELECT (SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-005'),'PENDING','EXPIRED','DEMO checkout expired',@admin,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY) WHERE NOT EXISTS(SELECT 1 FROM booking_history h JOIN bookings b ON b.booking_id=h.booking_id WHERE b.booking_code='DEMO-BK-005');
INSERT INTO notifications(user_id,title,message,type,sent_at)
SELECT @u1,'Xác nhận đặt vé DEMO-BK-001','Booking demo đã được thanh toán và phát hành vé.','EMAIL',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY) WHERE NOT EXISTS(SELECT 1 FROM notifications WHERE user_id=@u1 AND title='Xác nhận đặt vé DEMO-BK-001');

-- Keep schedule capacity aligned with inventory used by both public client and admin.
UPDATE schedules s SET available_seats=(SELECT COUNT(*) FROM trip_seat_inventory i WHERE i.schedule_id=s.schedule_id AND i.status='AVAILABLE') WHERE s.schedule_id IN(@trip1,@trip2,@trip3,@trip_old);

-- Extended fixtures for operations, CRM and sales.
SET @admin=(SELECT user_id FROM users WHERE email='admin@busbooking.local');
SET @customer_role=(SELECT role_id FROM roles WHERE role_name='CUSTOMER');
SET @ops_role=(SELECT role_id FROM roles WHERE role_name='OPERATIONS_MANAGER');
SET @dispatcher_role=(SELECT role_id FROM roles WHERE role_name='DISPATCHER');
SET @cashier_role=(SELECT role_id FROM roles WHERE role_name='CASHIER');
SET @support_role=(SELECT role_id FROM roles WHERE role_name='CUSTOMER_SUPPORT');
SET @sgn=(SELECT depot_id FROM depots WHERE code='DEMO-SGN');
SET @dlt=(SELECT depot_id FROM depots WHERE code='DEMO-DLT');
SET @cto=(SELECT depot_id FROM depots WHERE code='DEMO-CTO');

-- More branches and internal staff accounts.
INSERT INTO depots(code,name,type,address,latitude,longitude,phone,capacity,status,version) VALUES
('DEMO-NTR','Chi nhánh Nha Trang','TERMINAL','23 Tháng 10, Nha Trang, Khánh Hòa',12.2388000,109.1967000,'02583818181',40,'ACTIVE',0),
('DEMO-DNG','Chi nhánh Đà Nẵng','BRANCH','201 Tôn Đức Thắng, Đà Nẵng',16.0667000,108.1670000,'02363777788',45,'ACTIVE',0)
ON DUPLICATE KEY UPDATE name=VALUES(name),address=VALUES(address),status='ACTIVE';
SET @ntr=(SELECT depot_id FROM depots WHERE code='DEMO-NTR');
SET @dng=(SELECT depot_id FROM depots WHERE code='DEMO-DNG');

INSERT INTO users(full_name,email,password,phone,role_id,status,version) VALUES
('Trần Minh Đức','ops.manager@busbooking.local','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0907000001',@ops_role,'ACTIVE',0),
('Nguyễn Thảo Vy','dispatcher.sgn@busbooking.local','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0907000002',@dispatcher_role,'ACTIVE',0),
('Lê Hoàng Phúc','cashier.dlt@busbooking.local','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0907000003',@cashier_role,'ACTIVE',0),
('Phạm Ngọc Mai','support@busbooking.local','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0907000004',@support_role,'ACTIVE',0)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name),phone=VALUES(phone),role_id=VALUES(role_id),status='ACTIVE';
SET @ops=(SELECT user_id FROM users WHERE email='ops.manager@busbooking.local');
SET @dispatcher=(SELECT user_id FROM users WHERE email='dispatcher.sgn@busbooking.local');
SET @cashier=(SELECT user_id FROM users WHERE email='cashier.dlt@busbooking.local');
SET @support=(SELECT user_id FROM users WHERE email='support@busbooking.local');
INSERT IGNORE INTO user_roles(user_id,role_id) VALUES(@ops,@ops_role),(@dispatcher,@dispatcher_role),(@cashier,@cashier_role),(@support,@support_role);
INSERT INTO staff_profiles(user_id,employee_code,job_title,primary_depot_id,status,created_at,updated_at,version) VALUES
(@ops,'DEMO-NV-001','Quản lý vận hành',@sgn,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0),
(@dispatcher,'DEMO-NV-002','Điều hành chuyến',@sgn,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0),
(@cashier,'DEMO-NV-003','Thu ngân',@dlt,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0),
(@support,'DEMO-NV-004','Chăm sóc khách hàng',@sgn,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0)
ON DUPLICATE KEY UPDATE job_title=VALUES(job_title),primary_depot_id=VALUES(primary_depot_id),status='ACTIVE';
SET @sp_ops=(SELECT staff_profile_id FROM staff_profiles WHERE employee_code='DEMO-NV-001');
SET @sp_dispatcher=(SELECT staff_profile_id FROM staff_profiles WHERE employee_code='DEMO-NV-002');
SET @sp_cashier=(SELECT staff_profile_id FROM staff_profiles WHERE employee_code='DEMO-NV-003');
SET @sp_support=(SELECT staff_profile_id FROM staff_profiles WHERE employee_code='DEMO-NV-004');
INSERT IGNORE INTO staff_depot_scopes(staff_profile_id,depot_id) VALUES
(@sp_ops,@sgn),(@sp_ops,@dlt),(@sp_ops,@cto),(@sp_ops,@ntr),(@sp_ops,@dng),
(@sp_dispatcher,@sgn),(@sp_cashier,@dlt),(@sp_support,@sgn),(@sp_support,@dlt);

-- Fleet expansion: mixed availability, document expiry and parking states.
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Đỗ Anh Tuấn','0908000005','DEMO-B2-005','E',DATE_ADD(CURRENT_DATE,INTERVAL 310 DAY),'tuan.driver@demo.local',@ntr,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-005');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Vũ Thành Trung','0908000006','DEMO-B2-006','E',DATE_ADD(CURRENT_DATE,INTERVAL 18 DAY),'trung.driver@demo.local',@ntr,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-006');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Bùi Quốc Khánh','0908000007','DEMO-B2-007','E',DATE_ADD(CURRENT_DATE,INTERVAL 680 DAY),'khanh.driver@demo.local',@dng,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-007');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Ngô Minh Tâm','0908000008','DEMO-B2-008','D',DATE_ADD(CURRENT_DATE,INTERVAL 150 DAY),'tam.driver@demo.local',@sgn,'SUSPENDED',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-008');
INSERT INTO drivers(full_name,phone,license_number,license_class,license_expiry,email,primary_depot_id,status,created_at,updated_at,version)
SELECT 'Phan Hải Đăng','0908000009','DEMO-B2-009','E',DATE_ADD(CURRENT_DATE,INTERVAL 440 DAY),'dang.driver@demo.local',@cto,'ACTIVE',UTC_TIMESTAMP(),UTC_TIMESTAMP(),0 WHERE NOT EXISTS(SELECT 1 FROM drivers WHERE license_number='DEMO-B2-009');
UPDATE drivers SET
license_expiry=CASE license_number WHEN 'DEMO-B2-005' THEN DATE_ADD(CURRENT_DATE,INTERVAL 310 DAY) WHEN 'DEMO-B2-006' THEN DATE_ADD(CURRENT_DATE,INTERVAL 18 DAY) WHEN 'DEMO-B2-007' THEN DATE_ADD(CURRENT_DATE,INTERVAL 680 DAY) WHEN 'DEMO-B2-008' THEN DATE_ADD(CURRENT_DATE,INTERVAL 150 DAY) ELSE DATE_ADD(CURRENT_DATE,INTERVAL 440 DAY) END,
primary_depot_id=CASE license_number WHEN 'DEMO-B2-005' THEN @ntr WHEN 'DEMO-B2-006' THEN @ntr WHEN 'DEMO-B2-007' THEN @dng WHEN 'DEMO-B2-008' THEN @sgn ELSE @cto END,
status=CASE license_number WHEN 'DEMO-B2-008' THEN 'SUSPENDED' ELSE 'ACTIVE' END,updated_at=UTC_TIMESTAMP()
WHERE license_number IN('DEMO-B2-005','DEMO-B2-006','DEMO-B2-007','DEMO-B2-008','DEMO-B2-009');
SET @drv5=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-005');
SET @drv6=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-006');
SET @drv7=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-007');
SET @drv8=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-008');
SET @drv9=(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-009');

INSERT INTO buses(license_plate,bus_type,total_seats,driver_id,status,manufacturer,model_name,manufacture_year,current_depot_id,odometer_km,registration_expiry,inspection_expiry,insurance_expiry,version) VALUES
('79B-DEMO5','Limousine 16 chỗ',16,@drv5,'ACTIVE','Hyundai','Solati',2023,@ntr,73200,DATE_ADD(CURRENT_DATE,INTERVAL 420 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 120 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 250 DAY),0),
('79B-DEMO6','Limousine 16 chỗ',16,@drv6,'ACTIVE','Ford','Transit',2022,@ntr,138500,DATE_ADD(CURRENT_DATE,INTERVAL 290 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 25 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 170 DAY),0),
('43B-DEMO7','Limousine 16 chỗ',16,@drv7,'ACTIVE','Thaco','Mobihome',2024,@dng,38900,DATE_ADD(CURRENT_DATE,INTERVAL 620 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 275 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 390 DAY),0),
('51B-DEMO8','Limousine 16 chỗ',16,NULL,'INACTIVE','Hyundai','Solati',2020,@sgn,242000,DATE_ADD(CURRENT_DATE,INTERVAL 80 DAY),DATE_SUB(CURRENT_DATE,INTERVAL 5 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 45 DAY),0),
('65B-DEMO9','Limousine 16 chỗ',16,@drv9,'ACTIVE','Ford','Transit',2023,@cto,90250,DATE_ADD(CURRENT_DATE,INTERVAL 510 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 190 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 300 DAY),0)
ON DUPLICATE KEY UPDATE driver_id=VALUES(driver_id),status=VALUES(status),current_depot_id=VALUES(current_depot_id),odometer_km=VALUES(odometer_km),inspection_expiry=VALUES(inspection_expiry);
SET @bus5=(SELECT bus_id FROM buses WHERE license_plate='79B-DEMO5');
SET @bus6=(SELECT bus_id FROM buses WHERE license_plate='79B-DEMO6');
SET @bus7=(SELECT bus_id FROM buses WHERE license_plate='43B-DEMO7');
SET @bus8=(SELECT bus_id FROM buses WHERE license_plate='51B-DEMO8');
SET @bus9=(SELECT bus_id FROM buses WHERE license_plate='65B-DEMO9');
CREATE TEMPORARY TABLE demo_ext_seats(seat_number VARCHAR(10) PRIMARY KEY);
INSERT INTO demo_ext_seats VALUES ('A01'),('A02'),('A03'),('A04'),('B01'),('B02'),('B03'),('B04'),('C01'),('C02'),('C03'),('C04'),('D01'),('D02'),('D03'),('D04');
INSERT IGNORE INTO seats(bus_id,seat_number,status) SELECT b.bus_id,s.seat_number,'ACTIVE' FROM buses b CROSS JOIN demo_ext_seats s WHERE b.license_plate IN('79B-DEMO5','79B-DEMO6','43B-DEMO7','51B-DEMO8','65B-DEMO9');
DROP TEMPORARY TABLE demo_ext_seats;
INSERT INTO parking_slots(depot_id,slot_code,current_bus_id,status,version) VALUES
(@ntr,'DEMO-D01',@bus5,'OCCUPIED',0),(@ntr,'DEMO-D02',@bus6,'OCCUPIED',0),(@ntr,'DEMO-D03',NULL,'AVAILABLE',0),
(@dng,'DEMO-E01',@bus7,'OCCUPIED',0),(@dng,'DEMO-E02',NULL,'AVAILABLE',0),(@sgn,'DEMO-A04',@bus8,'MAINTENANCE',0),(@cto,'DEMO-C02',@bus9,'OCCUPIED',0)
ON DUPLICATE KEY UPDATE current_bus_id=VALUES(current_bus_id),status=VALUES(status);

INSERT INTO driver_documents(driver_id,type,document_number,issued_date,expiry_date,file_url,version)
SELECT @drv5,'DRIVING_LICENSE','DEMO-GPLX-005',DATE_SUB(CURRENT_DATE,INTERVAL 2 YEAR),DATE_ADD(CURRENT_DATE,INTERVAL 310 DAY),'/demo/driver/gplx-005.pdf',0
WHERE NOT EXISTS(SELECT 1 FROM driver_documents WHERE document_number='DEMO-GPLX-005');
INSERT INTO driver_documents(driver_id,type,document_number,issued_date,expiry_date,file_url,version)
SELECT @drv6,'DRIVING_LICENSE','DEMO-GPLX-006',DATE_SUB(CURRENT_DATE,INTERVAL 3 YEAR),DATE_ADD(CURRENT_DATE,INTERVAL 18 DAY),'/demo/driver/gplx-006.pdf',0
WHERE NOT EXISTS(SELECT 1 FROM driver_documents WHERE document_number='DEMO-GPLX-006');
INSERT INTO driver_leaves(driver_id,from_date,to_date,reason,status,version)
SELECT @drv8,CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 5 DAY),'Tạm đình chỉ chờ bổ sung hồ sơ','APPROVED',0
WHERE NOT EXISTS(SELECT 1 FROM driver_leaves WHERE driver_id=@drv8 AND reason='Tạm đình chỉ chờ bổ sung hồ sơ');
INSERT INTO bus_documents(bus_id,type,document_number,issued_date,expiry_date,file_url,version)
SELECT @bus6,'INSPECTION','DEMO-DK-006',DATE_SUB(CURRENT_DATE,INTERVAL 1 YEAR),DATE_ADD(CURRENT_DATE,INTERVAL 25 DAY),'/demo/bus/inspection-006.pdf',0
WHERE NOT EXISTS(SELECT 1 FROM bus_documents WHERE document_number='DEMO-DK-006');
INSERT INTO bus_documents(bus_id,type,document_number,issued_date,expiry_date,file_url,version)
SELECT @bus8,'INSPECTION','DEMO-DK-008',DATE_SUB(CURRENT_DATE,INTERVAL 1 YEAR),DATE_SUB(CURRENT_DATE,INTERVAL 5 DAY),'/demo/bus/inspection-008.pdf',0
WHERE NOT EXISTS(SELECT 1 FROM bus_documents WHERE document_number='DEMO-DK-008');

-- New stops, routes and trips covering operational states.
INSERT INTO stops(code,name,address,latitude,longitude,status,version) VALUES
('DEMO-NTR-BX','Bến xe phía Nam Nha Trang','Vĩnh Trung, Nha Trang',12.2265000,109.1700000,'ACTIVE',0),
('DEMO-DNG-BX','Bến xe Trung tâm Đà Nẵng','Tôn Đức Thắng, Đà Nẵng',16.0667000,108.1670000,'ACTIVE',0),
('DEMO-PR-01','Trạm Phan Rang','Quốc lộ 1A, Phan Rang',11.5643000,108.9886000,'ACTIVE',0)
ON DUPLICATE KEY UPDATE name=VALUES(name),address=VALUES(address),status='ACTIVE';
SET @st_sgn=(SELECT stop_id FROM stops WHERE code='DEMO-SGN-BXMĐ');
SET @st_ntr=(SELECT stop_id FROM stops WHERE code='DEMO-NTR-BX');
SET @st_dng=(SELECT stop_id FROM stops WHERE code='DEMO-DNG-BX');
SET @st_pr=(SELECT stop_id FROM stops WHERE code='DEMO-PR-01');
INSERT INTO routes(code,start_point,end_point,distance_km,base_price,estimated_time,status,version_number,effective_from,row_version) VALUES
('DEMO-SGN-NTR','TP.HCM','Nha Trang',430,380000,'08:00','ACTIVE',1,CURRENT_DATE,0),
('DEMO-NTR-SGN','Nha Trang','TP.HCM',430,380000,'08:00','ACTIVE',1,CURRENT_DATE,0),
('DEMO-SGN-DNG','TP.HCM','Đà Nẵng',960,650000,'15:30','ACTIVE',1,CURRENT_DATE,0),
('REV-DEMO-SGN-DNG','Đà Nẵng','TP.HCM',960,650000,'15:30','ACTIVE',1,CURRENT_DATE,0)
ON DUPLICATE KEY UPDATE base_price=VALUES(base_price),distance_km=VALUES(distance_km),status='ACTIVE';
SET @r4=(SELECT route_id FROM routes WHERE code='DEMO-SGN-NTR');
SET @r5=(SELECT route_id FROM routes WHERE code='DEMO-NTR-SGN');
SET @r6=(SELECT route_id FROM routes WHERE code='DEMO-SGN-DNG');
SET @r6_return=(SELECT route_id FROM routes WHERE code='REV-DEMO-SGN-DNG');
INSERT IGNORE INTO route_stops(route_id,stop_id,sequence_number,dwell_minutes,minutes_from_origin,pickup_allowed,dropoff_allowed) VALUES
(@r4,@st_sgn,1,15,0,TRUE,FALSE),(@r4,@st_pr,2,10,350,TRUE,TRUE),(@r4,@st_ntr,3,10,480,FALSE,TRUE),
(@r5,@st_ntr,1,15,0,TRUE,FALSE),(@r5,@st_pr,2,10,130,TRUE,TRUE),(@r5,@st_sgn,3,10,480,FALSE,TRUE),
(@r6,@st_sgn,1,15,0,TRUE,FALSE),(@r6,@st_ntr,2,15,480,TRUE,TRUE),(@r6,@st_dng,3,10,930,FALSE,TRUE),
(@r6_return,@st_dng,1,15,0,TRUE,FALSE),(@r6_return,@st_ntr,2,15,450,TRUE,TRUE),(@r6_return,@st_sgn,3,10,930,FALSE,TRUE);
INSERT INTO service_patterns(code,name,route_id,operating_days,departure_time,effective_from,effective_to,active,version) VALUES
('DEMO-SP-SGN-NTR','Sài Gòn - Nha Trang hằng ngày',@r4,'MON,TUE,WED,THU,FRI,SAT,SUN','20:00:00',CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 180 DAY),TRUE,0),
('DEMO-SP-NTR-SGN','Nha Trang - Sài Gòn hằng ngày',@r5,'MON,TUE,WED,THU,FRI,SAT,SUN','19:30:00',CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 180 DAY),TRUE,0)
ON DUPLICATE KEY UPDATE effective_from=VALUES(effective_from),effective_to=VALUES(effective_to),active=TRUE;

INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r4,@bus5,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 20 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 4 HOUR),16,'OPEN_FOR_SALE',@sgn,'DEMO-GATE-04',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-04');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r5,@bus6,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 19 HOUR)+INTERVAL 30 MINUTE,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 3 DAY),INTERVAL 3 HOUR)+INTERVAL 30 MINUTE,16,'OPEN_FOR_SALE',@ntr,'DEMO-GATE-05',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-05');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r6,@bus7,DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 4 DAY),INTERVAL 17 HOUR),DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 5 DAY),INTERVAL 8 HOUR)+INTERVAL 30 MINUTE,16,'DRAFT',@sgn,'DEMO-GATE-06',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-06');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT (SELECT route_id FROM routes WHERE code='DEMO-SGN-DLT'),(SELECT bus_id FROM buses WHERE license_plate='51B-DEMO1'),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 90 MINUTE),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 8 HOUR),16,'BOARDING',@sgn,'DEMO-GATE-07',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-GATE-07');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,version)
SELECT @r4,@bus5,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 9 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 8 DAY)+INTERVAL 1 HOUR,16,'ARRIVED',@sgn,'DEMO-HISTORY-02',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-HISTORY-02');
INSERT INTO schedules(route_id,bus_id,departure_time,arrival_time,available_seats,status,depot_id,boarding_gate,cancellation_reason,version)
SELECT @r5,@bus6,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY)+INTERVAL 3 HOUR,NULL,'CANCELLED',@ntr,'DEMO-HISTORY-03','Mưa lớn, tuyến đường tạm đóng',0 WHERE NOT EXISTS(SELECT 1 FROM schedules WHERE boarding_gate='DEMO-HISTORY-03');
UPDATE schedules SET departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 1 DAY),INTERVAL 20 HOUR),arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 4 HOUR),status='OPEN_FOR_SALE',cancellation_reason=NULL WHERE boarding_gate='DEMO-GATE-04';
UPDATE schedules SET departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 2 DAY),INTERVAL 19 HOUR)+INTERVAL 30 MINUTE,arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 3 DAY),INTERVAL 3 HOUR)+INTERVAL 30 MINUTE,status='OPEN_FOR_SALE',cancellation_reason=NULL WHERE boarding_gate='DEMO-GATE-05';
UPDATE schedules SET departure_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 4 DAY),INTERVAL 17 HOUR),arrival_time=DATE_ADD(DATE_ADD(CURRENT_DATE,INTERVAL 5 DAY),INTERVAL 8 HOUR)+INTERVAL 30 MINUTE,status='DRAFT',cancellation_reason=NULL WHERE boarding_gate='DEMO-GATE-06';
UPDATE schedules SET departure_time=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 90 MINUTE),arrival_time=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 8 HOUR),status='BOARDING',cancellation_reason=NULL WHERE boarding_gate='DEMO-GATE-07';
UPDATE schedules SET departure_time=DATE_SUB(UTC_TIMESTAMP(),INTERVAL 9 DAY),arrival_time=DATE_SUB(UTC_TIMESTAMP(),INTERVAL 8 DAY)+INTERVAL 1 HOUR,status='ARRIVED',cancellation_reason=NULL WHERE boarding_gate='DEMO-HISTORY-02';
UPDATE schedules SET departure_time=DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 DAY),arrival_time=DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY)+INTERVAL 3 HOUR,status='CANCELLED',cancellation_reason='Mưa lớn, tuyến đường tạm đóng' WHERE boarding_gate='DEMO-HISTORY-03';
SET @trip4=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-04');
SET @trip5=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-05');
SET @trip6=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-06');
SET @trip7=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-GATE-07');
SET @trip_hist2=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-HISTORY-02');
SET @trip_hist3=(SELECT schedule_id FROM schedules WHERE boarding_gate='DEMO-HISTORY-03');
INSERT IGNORE INTO trip_crew_assignments(schedule_id,driver_id,role) VALUES
(@trip4,@drv5,'PRIMARY_DRIVER'),(@trip4,@drv6,'SECONDARY_DRIVER'),(@trip5,@drv6,'PRIMARY_DRIVER'),(@trip6,@drv7,'PRIMARY_DRIVER'),(@trip7,(SELECT driver_id FROM drivers WHERE license_number='DEMO-B2-001'),'PRIMARY_DRIVER');

-- More customers for CRM filters and sales history.
INSERT INTO users(full_name,email,password,phone,role_id,status,version) VALUES
('Đặng Khánh Linh','linh.dang@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111001',@customer_role,'ACTIVE',0),
('Nguyễn Quốc Huy','huy.nguyen@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111002',@customer_role,'ACTIVE',0),
('Trần Mỹ Duyên','duyen.tran@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111003',@customer_role,'ACTIVE',0),
('Phạm Nhật Quang','quang.pham@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111004',@customer_role,'ACTIVE',0),
('Võ Bảo Trâm','tram.vo@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111005',@customer_role,'ACTIVE',0),
('Lê Thành Đạt','dat.le@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111006',@customer_role,'ACTIVE',0),
('Bùi Ngọc Yến','yen.bui@example.com','$2y$10$1J1atTeVA.YFzXPHc4rppeS2Xt2SM50.vEhspE.2D7TtWC2BfVGJW','0966111007',@customer_role,'ACTIVE',0)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name),phone=VALUES(phone),role_id=VALUES(role_id),status='ACTIVE';
INSERT IGNORE INTO user_roles(user_id,role_id) SELECT user_id,@customer_role FROM users WHERE email IN('linh.dang@example.com','huy.nguyen@example.com','duyen.tran@example.com','quang.pham@example.com','tram.vo@example.com','dat.le@example.com','yen.bui@example.com');
SET @u6=(SELECT user_id FROM users WHERE email='linh.dang@example.com');
SET @u7=(SELECT user_id FROM users WHERE email='huy.nguyen@example.com');
SET @u8=(SELECT user_id FROM users WHERE email='duyen.tran@example.com');
SET @u9=(SELECT user_id FROM users WHERE email='quang.pham@example.com');
SET @u10=(SELECT user_id FROM users WHERE email='tram.vo@example.com');
SET @u11=(SELECT user_id FROM users WHERE email='dat.le@example.com');
SET @u12=(SELECT user_id FROM users WHERE email='yen.bui@example.com');
INSERT INTO customer_profiles(user_id,date_of_birth,gender,address,blacklisted,version) VALUES
(@u6,'1994-02-15','FEMALE','Nha Trang, Khánh Hòa',FALSE,0),(@u7,'1989-11-03','MALE','Quận 7, TP.HCM',FALSE,0),
(@u8,'1998-07-22','FEMALE','Đà Nẵng',FALSE,0),(@u9,'1992-05-17','MALE','Phan Rang, Ninh Thuận',FALSE,0),
(@u10,'1996-09-09','FEMALE','Quận 1, TP.HCM',FALSE,0),(@u11,'1987-03-30','MALE','Ninh Kiều, Cần Thơ',FALSE,0),
(@u12,'2000-12-05','FEMALE','Thủ Đức, TP.HCM',FALSE,0)
ON DUPLICATE KEY UPDATE address=VALUES(address),blacklisted=FALSE;
INSERT INTO customer_tags(code,name,color,active) VALUES('DEMO-NEW','Khách mới','#13c2c2',TRUE),('DEMO-CORPORATE','Khách doanh nghiệp','#fa8c16',TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name),color=VALUES(color),active=TRUE;
SET @tag_new=(SELECT customer_tag_id FROM customer_tags WHERE code='DEMO-NEW');
SET @tag_corp=(SELECT customer_tag_id FROM customer_tags WHERE code='DEMO-CORPORATE');
INSERT IGNORE INTO customer_tag_assignments(user_id,customer_tag_id) VALUES(@u6,@tag_new),(@u8,@tag_new),(@u11,@tag_corp);

-- Pricing, sales and ticket lifecycle samples.
INSERT INTO promotions(code,description,discount_type,discount_value,start_date,end_date,status,min_order_amount,total_quota,per_customer_quota,used_count,archived,version) VALUES
('WELCOME30','Giảm 30.000đ cho khách mới','AMOUNT',30000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 DAY),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 120 DAY),'ACTIVE',200000,500,1,28,FALSE,0),
('WEEKEND15','Ưu đãi cuối tuần 15%','PERCENT',15,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 20 DAY),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 45 DAY),'ACTIVE',300000,200,2,64,FALSE,0)
ON DUPLICATE KEY UPDATE description=VALUES(description),end_date=VALUES(end_date),status='ACTIVE',used_count=VALUES(used_count),archived=FALSE;
SET @promo_welcome=(SELECT promotion_id FROM promotions WHERE code='WELCOME30');
SET @promo_weekend=(SELECT promotion_id FROM promotions WHERE code='WEEKEND15');

INSERT INTO bookings(booking_code,user_id,schedule_id,promotion_id,booking_date,status,total_amount,discount_amount,final_amount,sales_channel,cancellation_reason,version) VALUES
('DEMO-BK-006',@u6,@trip4,@promo_welcome,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),'CONFIRMED',760000,30000,730000,'WEB',NULL,0),
('DEMO-BK-007',@u7,@trip4,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'CONFIRMED',380000,0,380000,'MOBILE',NULL,0),
('DEMO-BK-008',@u8,@trip5,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 25 MINUTE),'PENDING',380000,0,380000,'WEB',NULL,0),
('DEMO-BK-009',@u9,@trip5,@promo_weekend,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'CONFIRMED',760000,114000,646000,'COUNTER',NULL,0),
('DEMO-BK-010',@u10,@trip_hist2,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 12 DAY),'CANCELLED',380000,0,380000,'WEB','Khách đổi lịch, đã hoàn tiền',0),
('DEMO-BK-011',@u11,@trip_hist3,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 6 DAY),'EXPIRED',380000,0,380000,'PHONE',NULL,0),
('DEMO-BK-012',@u12,@trip7,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'CONFIRMED',640000,0,640000,'MOBILE',NULL,0),
('DEMO-BK-013',@u6,@trip_hist2,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 11 DAY),'COMPLETED',760000,0,760000,'PARTNER',NULL,0),
('DEMO-BK-014',(SELECT user_id FROM users WHERE email='lan.anh@example.com'),@trip4,@promo_weekend,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 HOUR),'CONFIRMED',380000,57000,323000,'WEB',NULL,0),
('DEMO-BK-015',(SELECT user_id FROM users WHERE email='hoang.le@example.com'),@trip5,NULL,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 HOUR),'CONFIRMED',380000,0,380000,'COUNTER',NULL,0)
ON DUPLICATE KEY UPDATE user_id=VALUES(user_id),schedule_id=VALUES(schedule_id),status=VALUES(status),total_amount=VALUES(total_amount),discount_amount=VALUES(discount_amount),final_amount=VALUES(final_amount),sales_channel=VALUES(sales_channel),cancellation_reason=VALUES(cancellation_reason);

SET @bk6=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-006');
SET @bk7=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-007');
SET @bk8=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-008');
SET @bk9=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-009');
SET @bk10=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-010');
SET @bk12=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-012');
SET @bk13=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-013');
SET @bk14=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-014');
SET @bk15=(SELECT booking_id FROM bookings WHERE booking_code='DEMO-BK-015');
SET @b5a1=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='A01');
SET @b5a2=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='A02');
SET @b5a3=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='A03');
SET @b5b1=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='B01');
SET @b5c1=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='C01');
SET @b5c2=(SELECT seat_id FROM seats WHERE bus_id=@bus5 AND seat_number='C02');
SET @b6a1=(SELECT seat_id FROM seats WHERE bus_id=@bus6 AND seat_number='A01');
SET @b6a2=(SELECT seat_id FROM seats WHERE bus_id=@bus6 AND seat_number='A02');
SET @b6a3=(SELECT seat_id FROM seats WHERE bus_id=@bus6 AND seat_number='A03');
SET @b6b1=(SELECT seat_id FROM seats WHERE bus_id=@bus6 AND seat_number='B01');
SET @oldbus1=(SELECT bus_id FROM buses WHERE license_plate='51B-DEMO1');
SET @old_a3=(SELECT seat_id FROM seats WHERE bus_id=@oldbus1 AND seat_number='A03');
SET @old_a4=(SELECT seat_id FROM seats WHERE bus_id=@oldbus1 AND seat_number='A04');
INSERT IGNORE INTO booking_seats(booking_id,seat_id) VALUES
(@bk6,@b5a1),(@bk6,@b5a2),(@bk7,@b5a3),(@bk8,@b6a1),(@bk9,@b6a2),(@bk9,@b6a3),
(@bk10,@b5b1),(@bk12,@old_a3),(@bk12,@old_a4),(@bk13,@b5c1),(@bk13,@b5c2),(@bk14,@b5b1),(@bk15,@b6b1);

INSERT IGNORE INTO trip_seat_inventory(schedule_id,seat_id,status,price_snapshot)
SELECT sch.schedule_id,s.seat_id,'AVAILABLE',CAST(r.base_price AS DECIMAL(19,2)) FROM schedules sch JOIN seats s ON s.bus_id=sch.bus_id JOIN routes r ON r.route_id=sch.route_id
WHERE sch.schedule_id IN(@trip4,@trip5,@trip6,@trip7,@trip_hist2,@trip_hist3);
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk6 WHERE schedule_id=@trip4 AND seat_id IN(@b5a1,@b5a2);
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk7 WHERE schedule_id=@trip4 AND seat_id=@b5a3;
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk14 WHERE schedule_id=@trip4 AND seat_id=@b5b1;
UPDATE trip_seat_inventory SET status='HELD',booking_id=@bk8,hold_token='DEMO-HOLD-008',hold_expires_at=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 25 MINUTE) WHERE schedule_id=@trip5 AND seat_id=@b6a1;
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk9 WHERE schedule_id=@trip5 AND seat_id IN(@b6a2,@b6a3);
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk15 WHERE schedule_id=@trip5 AND seat_id=@b6b1;
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk12 WHERE schedule_id=@trip7 AND seat_id IN(@old_a3,@old_a4);
UPDATE trip_seat_inventory SET status='BOOKED',booking_id=@bk13 WHERE schedule_id=@trip_hist2 AND seat_id IN(@b5c1,@b5c2);
SET @inv8=(SELECT inventory_id FROM trip_seat_inventory WHERE schedule_id=@trip5 AND seat_id=@b6a1);
INSERT INTO seat_holds(hold_token,inventory_id,booking_id,expires_at,released,version) VALUES('DEMO-HOLD-008',@inv8,@bk8,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 25 MINUTE),FALSE,0)
ON DUPLICATE KEY UPDATE inventory_id=VALUES(inventory_id),booking_id=VALUES(booking_id),expires_at=VALUES(expires_at),released=FALSE;

INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk6,'VNPAY','DEMO-VNPAY-006',730000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-006');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk7,'CARD','DEMO-CARD-007',380000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CARD-007');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk8,'VNPAY','DEMO-VNPAY-008',380000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 20 MINUTE),'PENDING' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-008');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk9,'CASH','DEMO-CASH-009',646000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CASH-009');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk10,'VNPAY','DEMO-VNPAY-010',380000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 12 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-010');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk12,'VNPAY','DEMO-VNPAY-012',640000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-012');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk13,'CARD','DEMO-CARD-013',760000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 11 DAY),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CARD-013');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk14,'VNPAY','DEMO-VNPAY-014',323000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 HOUR),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-VNPAY-014');
INSERT INTO payments(booking_id,method,transaction_id,amount,payment_time,status)
SELECT @bk15,'CASH','DEMO-CASH-015',380000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 HOUR),'SUCCESS' WHERE NOT EXISTS(SELECT 1 FROM payments WHERE transaction_id='DEMO-CASH-015');
SET @pay6=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-VNPAY-006');
SET @pay7=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CARD-007');
SET @pay9=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CASH-009');
SET @pay10=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-VNPAY-010');
SET @pay12=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-VNPAY-012');
SET @pay13=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CARD-013');
SET @pay14=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-VNPAY-014');
SET @pay15=(SELECT payment_id FROM payments WHERE transaction_id='DEMO-CASH-015');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay6,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),0,730000,'DEMO-INV-006' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-006');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay7,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),0,380000,'DEMO-INV-007' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-007');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay9,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),0,646000,'DEMO-INV-009' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-009');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay12,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),0,640000,'DEMO-INV-012' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-012');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay13,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 11 DAY),0,760000,'DEMO-INV-013' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-013');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay14,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 HOUR),0,323000,'DEMO-INV-014' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-014');
INSERT INTO invoices(payment_id,issued_date,tax,total,invoice_number)
SELECT @pay15,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 HOUR),0,380000,'DEMO-INV-015' WHERE NOT EXISTS(SELECT 1 FROM invoices WHERE invoice_number='DEMO-INV-015');

INSERT INTO tickets(ticket_code,booking_id,seat_id,price,qr_nonce,issued_at,status,version) VALUES
('DEMO-TK-006-A01',@bk6,@b5a1,365000,'DEMO-NONCE-006-A01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),'ISSUED',0),
('DEMO-TK-006-A02',@bk6,@b5a2,365000,'DEMO-NONCE-006-A02',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),'ISSUED',0),
('DEMO-TK-007-A03',@bk7,@b5a3,380000,'DEMO-NONCE-007-A03',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),'ISSUED',0),
('DEMO-TK-009-A02',@bk9,@b6a2,323000,'DEMO-NONCE-009-A02',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'ISSUED',0),
('DEMO-TK-009-A03',@bk9,@b6a3,323000,'DEMO-NONCE-009-A03',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 4 DAY),'ISSUED',0),
('DEMO-TK-010-B01',@bk10,@b5b1,380000,'DEMO-NONCE-010-B01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 12 DAY),'REFUNDED',0),
('DEMO-TK-012-A03',@bk12,@old_a3,320000,'DEMO-NONCE-012-A03',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'CHECKED_IN',0),
('DEMO-TK-012-A04',@bk12,@old_a4,320000,'DEMO-NONCE-012-A04',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),'ISSUED',0),
('DEMO-TK-013-C01',@bk13,@b5c1,380000,'DEMO-NONCE-013-C01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 11 DAY),'USED',0),
('DEMO-TK-013-C02',@bk13,@b5c2,380000,'DEMO-NONCE-013-C02',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 11 DAY),'NO_SHOW',0),
('DEMO-TK-014-B01',@bk14,@b5b1,323000,'DEMO-NONCE-014-B01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 HOUR),'ISSUED',0),
('DEMO-TK-015-B01',@bk15,@b6b1,380000,'DEMO-NONCE-015-B01',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 HOUR),'ISSUED',0)
ON DUPLICATE KEY UPDATE booking_id=VALUES(booking_id),seat_id=VALUES(seat_id),price=VALUES(price),status=VALUES(status);
SET @tk12=(SELECT ticket_id FROM tickets WHERE ticket_code='DEMO-TK-012-A03');
INSERT IGNORE INTO check_in_records(ticket_id,idempotency_key,action,result_status,device_id,actor_user_id,scanned_at) VALUES(@tk12,'DEMO-CHECKIN-012','CHECK_IN','CHECKED_IN','MOBILE-SGN-01',@dispatcher,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 15 MINUTE));
INSERT INTO ticket_events(ticket_id,event_type,from_status,to_status,actor_user_id,device_id,details,occurred_at)
SELECT @tk12,'CHECK_IN','ISSUED','CHECKED_IN',@dispatcher,'MOBILE-SGN-01','Khách đã có mặt tại cửa đón',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 15 MINUTE)
WHERE NOT EXISTS(SELECT 1 FROM ticket_events WHERE ticket_id=@tk12 AND device_id='MOBILE-SGN-01');
INSERT INTO refunds(payment_id,amount,reason,status,requested_by_user_id,decided_by_user_id,decision_note,requested_at,decided_at,completed_at,version)
SELECT @pay10,380000,'Khách đổi lịch trước giờ khởi hành','COMPLETED',@support,@ops,'Đủ điều kiện hoàn toàn bộ',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 10 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 10 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 9 DAY),0
WHERE NOT EXISTS(SELECT 1 FROM refunds WHERE payment_id=@pay10 AND amount=380000);
INSERT INTO refunds(payment_id,amount,reason,status,requested_by_user_id,requested_at,version)
SELECT @pay14,50000,'Điều chỉnh giá do thay đổi điểm đón','REQUESTED',@support,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 HOUR),0
WHERE NOT EXISTS(SELECT 1 FROM refunds WHERE payment_id=@pay14 AND amount=50000);

-- Maintenance, running costs and support workload.
SET @vendor=(SELECT MIN(vendor_id) FROM vendors WHERE name='DEMO Garage Thành Công');
INSERT INTO maintenance_work_orders(code,bus_id,vendor_id,type,status,description,scheduled_at,started_at,completed_at,odometer_km,total_cost,version) VALUES
('DEMO-WO-003',@bus5,@vendor,'PERIODIC','COMPLETED','Bảo dưỡng định kỳ và thay dầu',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 20 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 20 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 19 DAY),72000,2800000,0),
('DEMO-WO-004',@bus6,@vendor,'INSPECTION','SCHEDULED','Kiểm tra trước hạn đăng kiểm',DATE_ADD(UTC_TIMESTAMP(),INTERVAL 8 DAY),NULL,NULL,139000,1500000,0),
('DEMO-WO-005',@bus8,@vendor,'EMERGENCY','IN_PROGRESS','Khắc phục hệ thống điện và đăng kiểm quá hạn',DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),NULL,242000,12400000,0)
ON DUPLICATE KEY UPDATE status=VALUES(status),scheduled_at=VALUES(scheduled_at),started_at=VALUES(started_at),completed_at=VALUES(completed_at),total_cost=VALUES(total_cost);
INSERT INTO vehicle_expenses(bus_id,depot_id,type,amount,incurred_at,odometer_km,note,version)
SELECT @bus5,@ntr,'FUEL',2860000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 2 DAY),73120,'DEMO fuel Nha Trang',0 WHERE NOT EXISTS(SELECT 1 FROM vehicle_expenses WHERE note='DEMO fuel Nha Trang');
INSERT INTO vehicle_expenses(bus_id,depot_id,type,amount,incurred_at,odometer_km,note,version)
SELECT @bus6,@ntr,'TOLL',780000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 3 DAY),138420,'DEMO toll Nha Trang',0 WHERE NOT EXISTS(SELECT 1 FROM vehicle_expenses WHERE note='DEMO toll Nha Trang');
INSERT INTO vehicle_expenses(bus_id,depot_id,type,amount,incurred_at,odometer_km,note,version)
SELECT @bus7,@dng,'FUEL',4150000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 5 DAY),38700,'DEMO fuel Da Nang',0 WHERE NOT EXISTS(SELECT 1 FROM vehicle_expenses WHERE note='DEMO fuel Da Nang');
INSERT INTO vehicle_expenses(bus_id,depot_id,type,amount,incurred_at,odometer_km,note,version)
SELECT @bus9,@cto,'CLEANING',450000,DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1 DAY),90220,'DEMO cleaning Can Tho',0 WHERE NOT EXISTS(SELECT 1 FROM vehicle_expenses WHERE note='DEMO cleaning Can Tho');

INSERT INTO support_cases(case_code,customer_id,assigned_to_user_id,subject,description,priority,status,due_at,resolved_at,version) VALUES
('SUP-DEMO-003',@u8,@support,'Không áp dụng được mã WELCOME30','Khách mới cần hỗ trợ kiểm tra điều kiện đơn tối thiểu.','NORMAL','OPEN',DATE_ADD(UTC_TIMESTAMP(),INTERVAL 12 HOUR),NULL,0),
('SUP-DEMO-004',@u10,@support,'Theo dõi tiền hoàn vé','Khách chưa thấy tiền hoàn về tài khoản sau khi hủy vé.','HIGH','IN_PROGRESS',DATE_ADD(UTC_TIMESTAMP(),INTERVAL 4 HOUR),NULL,0),
('SUP-DEMO-005',@u12,@support,'Báo quên hành lý trên xe','Khách để quên túi xách nhỏ trên chuyến DEMO-GATE-07.','URGENT','OPEN',DATE_ADD(UTC_TIMESTAMP(),INTERVAL 2 HOUR),NULL,0)
ON DUPLICATE KEY UPDATE assigned_to_user_id=VALUES(assigned_to_user_id),priority=VALUES(priority),status=VALUES(status),due_at=VALUES(due_at);
SET @case4=(SELECT support_case_id FROM support_cases WHERE case_code='SUP-DEMO-004');
INSERT INTO support_case_comments(support_case_id,author_user_id,content,internal_note,created_at)
SELECT @case4,@support,'Đã xác nhận lệnh hoàn thành công, đang đối chiếu thời gian xử lý của ngân hàng.',TRUE,UTC_TIMESTAMP()
WHERE NOT EXISTS(SELECT 1 FROM support_case_comments WHERE support_case_id=@case4 AND content LIKE 'Đã xác nhận lệnh hoàn%');

-- Keep capacity exactly synchronized with inventory for both admin and public clients.
UPDATE schedules s SET available_seats=(SELECT COUNT(*) FROM trip_seat_inventory i WHERE i.schedule_id=s.schedule_id AND i.status='AVAILABLE')
WHERE s.schedule_id IN(@trip4,@trip5,@trip6,@trip7,@trip_hist2,@trip_hist3);

COMMIT;
