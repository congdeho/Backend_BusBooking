-- Run against the local mysql-demo database after loading the base demo dataset.
-- MySQL stores these datetimes in UTC. The timetable below uses Vietnam time.
SET NAMES utf8mb4;
SET time_zone = '+00:00';
SET @demo_start_date = DATE(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '+07:00')) + INTERVAL 1 DAY;

CREATE TEMPORARY TABLE demo_timetable (
    trip_no INT PRIMARY KEY,
    day_offset INT NOT NULL,
    departure_local TIME NOT NULL,
    duration_minutes INT NOT NULL,
    route_code VARCHAR(30) NOT NULL,
    license_plate VARCHAR(20) NOT NULL,
    depot_code VARCHAR(30) NOT NULL
);

INSERT INTO demo_timetable VALUES
-- TP.HCM / Đà Lạt
( 1, 0, '08:00', 390, 'DEMO-SGN-DLT', '51B-DEMO1', 'DEMO-SGN'),
( 2, 1, '09:00', 390, 'DEMO-DLT-SGN', '51B-DEMO1', 'DEMO-DLT'),
( 3, 0, '18:00', 390, 'DEMO-SGN-DLT', '51B-DEMO2', 'DEMO-SGN'),
( 4, 1, '18:00', 390, 'DEMO-DLT-SGN', '51B-DEMO2', 'DEMO-DLT'),
( 5, 3, '08:00', 390, 'DEMO-SGN-DLT', '51B-DEMO1', 'DEMO-SGN'),
( 6, 4, '09:00', 390, 'DEMO-DLT-SGN', '51B-DEMO1', 'DEMO-DLT'),
( 7, 5, '08:00', 390, 'DEMO-SGN-DLT', '51B-DEMO1', 'DEMO-SGN'),
( 8, 6, '09:00', 390, 'DEMO-DLT-SGN', '51B-DEMO1', 'DEMO-DLT'),
-- TP.HCM / Cần Thơ
( 9, 0, '07:30', 210, 'REV-DEMO-SGN-CTO', '65B-DEMO9', 'DEMO-CTO'),
(10, 0, '14:00', 210, 'DEMO-SGN-CTO',     '65B-DEMO9', 'DEMO-SGN'),
(11, 2, '07:30', 210, 'REV-DEMO-SGN-CTO', '65B-DEMO9', 'DEMO-CTO'),
(12, 2, '14:00', 210, 'DEMO-SGN-CTO',     '65B-DEMO9', 'DEMO-SGN'),
(13, 4, '07:30', 210, 'REV-DEMO-SGN-CTO', '65B-DEMO9', 'DEMO-CTO'),
(14, 4, '14:00', 210, 'DEMO-SGN-CTO',     '65B-DEMO9', 'DEMO-SGN'),
-- TP.HCM / Nha Trang, Đà Nẵng
(15, 0, '12:00', 480, 'DEMO-NTR-SGN',     '79B-DEMO5', 'DEMO-NTR'),
(16, 1, '12:30', 480, 'DEMO-SGN-NTR',     '79B-DEMO5', 'DEMO-SGN'),
(17, 3, '07:30', 480, 'DEMO-NTR-SGN',     '79B-DEMO5', 'DEMO-NTR'),
(18, 4, '12:30', 480, 'DEMO-SGN-NTR',     '79B-DEMO5', 'DEMO-SGN'),
(19, 1, '18:00', 930, 'REV-DEMO-SGN-DNG', '43B-DEMO7', 'DEMO-DNG'),
(20, 5, '17:30', 930, 'DEMO-SGN-DNG',     '43B-DEMO7', 'DEMO-SGN'),
-- TP.HCM / Vũng Tàu, Bình Thuận, Buôn Ma Thuột, Phan Rang
(21, 2, '08:00', 150, 'SG-VT',      '51B-DEMO1', 'DEMO-SGN'),
(22, 2, '15:00', 150, 'REV-SG-VT',  '51B-DEMO1', 'DEMO-SGN'),
(23, 2, '10:00', 150, 'SG-VT',      '51B-DEMO2', 'DEMO-SGN'),
(24, 2, '17:00', 150, 'REV-SG-VT',  '51B-DEMO2', 'DEMO-SGN'),
(25, 3, '08:00', 240, 'SG-BT',      '51B-DEMO2', 'DEMO-SGN'),
(26, 3, '16:00', 240, 'REV-SG-BT',  '51B-DEMO2', 'DEMO-SGN'),
(27, 4, '08:00', 450, 'SG-BMT',     '51B-DEMO2', 'DEMO-SGN'),
(28, 5, '09:00', 450, 'REV-SG-BMT', '51B-DEMO2', 'DEMO-SGN'),
(29, 6, '07:30', 360, 'SG-PR',      '51B-DEMO2', 'DEMO-SGN'),
(30, 6, '16:30', 360, 'REV-SG-PR',  '51B-DEMO2', 'DEMO-SGN');

CREATE TEMPORARY TABLE demo_refresh_checks (
    eligible_trip_count INT CONSTRAINT demo_requires_30_eligible_trips CHECK (eligible_trip_count = 30),
    conflict_count INT CONSTRAINT demo_requires_clear_timetable CHECK (conflict_count = 0)
);

START TRANSACTION;

CREATE TEMPORARY TABLE demo_refresh_plan AS
SELECT CONCAT('DEMO-RECENT-', @demo_start_date, '-', LPAD(t.trip_no, 2, '0')) AS gate,
       r.route_id, b.bus_id, d.driver_id, depot.depot_id,
       CONVERT_TZ(TIMESTAMP(@demo_start_date + INTERVAL t.day_offset DAY, t.departure_local), '+07:00', '+00:00') AS departure_utc,
       t.duration_minutes, r.base_price,
       (SELECT COUNT(*) FROM seats se WHERE se.bus_id = b.bus_id AND se.status = 'ACTIVE') AS available_count
FROM demo_timetable t
JOIN routes r ON r.code = t.route_code AND r.status = 'ACTIVE'
JOIN buses b ON b.license_plate = t.license_plate AND b.status = 'ACTIVE'
JOIN drivers d ON d.driver_id = b.driver_id AND d.status = 'ACTIVE'
JOIN depots depot ON depot.code = t.depot_code AND depot.status = 'ACTIVE'
WHERE COALESCE(b.registration_expiry, '9999-12-31') >= @demo_start_date + INTERVAL t.day_offset DAY
  AND COALESCE(b.inspection_expiry, '9999-12-31') >= @demo_start_date + INTERVAL t.day_offset DAY
  AND COALESCE(b.insurance_expiry, '9999-12-31') >= @demo_start_date + INTERVAL t.day_offset DAY
  AND d.license_expiry >= @demo_start_date + INTERVAL t.day_offset DAY;

INSERT INTO demo_refresh_checks (eligible_trip_count)
SELECT COUNT(*) FROM demo_refresh_plan WHERE available_count > 0;

-- Match named demo fixtures and the expired departures created by V12/V13.
-- Retain every trip with a booking, occupied inventory or a recorded seat hold.
CREATE TEMPORARY TABLE demo_retired_trips (schedule_id BIGINT PRIMARY KEY);
INSERT INTO demo_retired_trips
SELECT s.schedule_id
FROM schedules s
JOIN routes r ON r.route_id = s.route_id
JOIN buses b ON b.bus_id = s.bus_id
LEFT JOIN demo_refresh_plan p ON p.gate = s.boarding_gate
WHERE p.gate IS NULL
  AND (
      s.boarding_gate LIKE 'DEMO-RECENT-%'
      OR s.boarding_gate LIKE 'DEMO-LOCAL-%'
      OR (
          s.departure_time < UTC_TIMESTAMP()
          AND (
              s.boarding_gate IN ('DEMO-GATE-01', 'DEMO-GATE-02', 'DEMO-GATE-03',
                                  'DEMO-GATE-04', 'DEMO-GATE-05', 'DEMO-GATE-06', 'DEMO-GATE-07')
              OR (
                  s.boarding_gate IS NULL AND s.depot_id IS NULL AND s.version = 0
                  AND s.status = 'OPEN_FOR_SALE'
                  AND b.license_plate REGEXP '^[0-9]+B-DEMO[0-9]+$'
                  AND (
                      (r.code IN ('SG-PR', 'SG-VT', 'SG-BMT', 'SG-BT')
                          AND TIME(s.departure_time) = CAST('07:00:00' AS TIME))
                      OR (r.code IN ('REV-DEMO-SGN-CTO', 'REV-DEMO-SGN-DNG',
                                     'REV-SG-PR', 'REV-SG-VT', 'REV-SG-BMT', 'REV-SG-BT')
                          AND TIME(s.departure_time) = CAST('16:00:00' AS TIME))
                  )
              )
          )
      )
  )
  AND NOT EXISTS (SELECT 1 FROM bookings bk WHERE bk.schedule_id = s.schedule_id)
  AND NOT EXISTS (
      SELECT 1 FROM trip_seat_inventory i
      LEFT JOIN seat_holds h ON h.inventory_id = i.inventory_id
      WHERE i.schedule_id = s.schedule_id
        AND (i.booking_id IS NOT NULL OR i.status IN ('HELD', 'BOOKED') OR h.seat_hold_id IS NOT NULL)
  );

DELETE c FROM trip_crew_assignments c JOIN demo_retired_trips t ON t.schedule_id = c.schedule_id;
DELETE i FROM trip_seat_inventory i JOIN demo_retired_trips t ON t.schedule_id = i.schedule_id;
DELETE s FROM schedules s JOIN demo_retired_trips t ON t.schedule_id = s.schedule_id;

-- Reject overlaps with existing trips and within the new timetable.
INSERT INTO demo_refresh_checks (conflict_count)
SELECT COUNT(*)
FROM demo_refresh_plan p
JOIN schedules s ON s.departure_time < p.departure_utc + INTERVAL p.duration_minutes MINUTE
                AND s.arrival_time > p.departure_utc
WHERE s.status NOT IN ('CANCELLED', 'ARRIVED', 'COMPLETED')
  AND NOT (s.boarding_gate <=> p.gate)
  AND (s.bus_id = p.bus_id OR EXISTS (
      SELECT 1 FROM trip_crew_assignments c WHERE c.schedule_id = s.schedule_id AND c.driver_id = p.driver_id
  ));

INSERT INTO demo_refresh_checks (conflict_count)
SELECT COUNT(*) FROM (
    SELECT departure_utc,
           MAX(departure_utc + INTERVAL duration_minutes MINUTE)
               OVER (PARTITION BY bus_id ORDER BY departure_utc, gate ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS previous_arrival,
           MAX(departure_utc + INTERVAL duration_minutes MINUTE)
               OVER (PARTITION BY driver_id ORDER BY departure_utc, gate ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS previous_driver_arrival
    FROM demo_refresh_plan
) t WHERE departure_utc < previous_arrival OR departure_utc < previous_driver_arrival;

CREATE TEMPORARY TABLE demo_new_trips AS
SELECT p.* FROM demo_refresh_plan p
LEFT JOIN schedules s ON s.boarding_gate = p.gate
WHERE s.schedule_id IS NULL;

INSERT INTO schedules (route_id, bus_id, departure_time, arrival_time, available_seats, status, depot_id, boarding_gate, version)
SELECT route_id, bus_id, departure_utc, departure_utc + INTERVAL duration_minutes MINUTE,
       available_count, 'OPEN_FOR_SALE', depot_id, gate, 0
FROM demo_new_trips
ORDER BY departure_utc;

INSERT INTO trip_crew_assignments (schedule_id, driver_id, role)
SELECT s.schedule_id, t.driver_id, 'PRIMARY_DRIVER'
FROM demo_new_trips t JOIN schedules s ON s.boarding_gate = t.gate;

INSERT INTO trip_seat_inventory (schedule_id, seat_id, status, price_snapshot)
SELECT s.schedule_id, se.seat_id, IF(se.status = 'ACTIVE', 'AVAILABLE', 'BLOCKED'), t.base_price
FROM demo_new_trips t
JOIN schedules s ON s.boarding_gate = t.gate
JOIN seats se ON se.bus_id = s.bus_id;

INSERT INTO demo_refresh_checks (eligible_trip_count)
SELECT COUNT(*) FROM demo_refresh_plan p JOIN schedules s ON s.boarding_gate = p.gate;

COMMIT;

SELECT COUNT(*) AS cleaned_empty_demo_trips FROM demo_retired_trips;
SELECT COUNT(*) AS demo_trips,
       COUNT(DISTINCT s.route_id) AS route_directions,
       SUM(s.available_seats) AS available_seats,
       MIN(CONVERT_TZ(s.departure_time, '+00:00', '+07:00')) AS first_departure_vn,
       MAX(CONVERT_TZ(s.departure_time, '+00:00', '+07:00')) AS last_departure_vn
FROM demo_refresh_plan p JOIN schedules s ON s.boarding_gate = p.gate;
