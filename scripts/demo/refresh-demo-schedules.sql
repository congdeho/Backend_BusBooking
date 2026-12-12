-- Local mysql-demo only. Load mysql-demo-data.sql before running this script.
-- Plan departures in Vietnam time and store schedule timestamps in UTC.
SET NAMES utf8mb4;
SET time_zone = '+00:00';
SET @demo_now = UTC_TIMESTAMP() + INTERVAL 7 HOUR;
SET @demo_now_utc = @demo_now - INTERVAL 7 HOUR;
SET @demo_start_date = DATE(@demo_now);
SET @demo_end_date = @demo_start_date + INTERVAL 7 DAY;

CREATE TEMPORARY TABLE demo_corridors (
    corridor VARCHAR(3) PRIMARY KEY,
    outbound VARCHAR(30) NOT NULL,
    inbound VARCHAR(30) NOT NULL,
    inbound_depot VARCHAR(30) NOT NULL,
    duration_minutes INT NOT NULL,
    departure_local TIME NOT NULL
);

INSERT INTO demo_corridors VALUES
('DLT', 'DEMO-SGN-DLT', 'DEMO-DLT-SGN',     'DEMO-DLT', 390, '18:00'),
('CTO', 'DEMO-SGN-CTO', 'REV-DEMO-SGN-CTO', 'DEMO-CTO', 210, '18:30'),
('NTR', 'DEMO-SGN-NTR', 'DEMO-NTR-SGN',     'DEMO-NTR', 480, '20:30'),
('DNG', 'DEMO-SGN-DNG', 'REV-DEMO-SGN-DNG', 'DEMO-DNG', 930, '19:00'),
('PR',  'SG-PR',        'REV-SG-PR',        'DEMO-SGN', 360, '16:30'),
('VT',  'SG-VT',        'REV-SG-VT',        'DEMO-SGN', 150, '16:00'),
('BMT', 'SG-BMT',       'REV-SG-BMT',       'DEMO-SGN', 450, '19:30'),
('BT',  'SG-BT',        'REV-SG-BT',        'DEMO-SGN', 240, '17:00');

CREATE TEMPORARY TABLE demo_refresh_checks (
    refresh_lock INT CONSTRAINT demo_refresh_lock_required CHECK (refresh_lock = 1),
    missing_resources INT CONSTRAINT demo_refresh_requires_active_resources CHECK (missing_resources = 0),
    conflicts INT CONSTRAINT demo_refresh_requires_clear_timetable CHECK (conflicts = 0)
);
INSERT INTO demo_refresh_checks (refresh_lock)
VALUES (COALESCE(GET_LOCK(CONCAT(DATABASE(), ':demo-schedules'), 10), 0));

START TRANSACTION;

-- These 3 vehicles per corridor belong only to the rolling demo timetable.
-- The first two rotate directions each day. The third adds a return pair every four days.
CREATE TEMPORARY TABLE demo_fleet AS
SELECT c.corridor, fleet.bus_no,
       CONCAT('DEMO-ROLL-', c.corridor, '-', fleet.bus_no) AS fixture_key,
       depot.depot_id
FROM demo_corridors c
CROSS JOIN (SELECT 1 AS bus_no UNION ALL SELECT 2 UNION ALL SELECT 3) fleet
JOIN depots depot ON depot.code = 'DEMO-SGN' AND depot.status = 'ACTIVE';

INSERT INTO drivers (full_name, license_number, license_class, license_expiry, primary_depot_id, status, created_at, updated_at, version)
SELECT CONCAT('Tài xế demo ', f.corridor, ' ', f.bus_no), f.fixture_key, 'E', @demo_start_date + INTERVAL 5 YEAR,
       f.depot_id, 'ACTIVE', UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0
FROM demo_fleet f
WHERE NOT EXISTS (SELECT 1 FROM drivers d WHERE d.license_number = f.fixture_key);

INSERT INTO buses (license_plate, bus_type, total_seats, driver_id, status, current_depot_id,
                   registration_expiry, inspection_expiry, insurance_expiry, version)
SELECT f.fixture_key, 'Limousine 16 chỗ', 16, d.driver_id, 'ACTIVE', f.depot_id,
       @demo_start_date + INTERVAL 5 YEAR, @demo_start_date + INTERVAL 5 YEAR, @demo_start_date + INTERVAL 5 YEAR, 0
FROM demo_fleet f
JOIN drivers d ON d.license_number = f.fixture_key
WHERE NOT EXISTS (SELECT 1 FROM buses b WHERE b.license_plate = f.fixture_key);

CREATE TEMPORARY TABLE demo_seat_numbers (seat_number VARCHAR(10) PRIMARY KEY);
INSERT INTO demo_seat_numbers VALUES
('A01'), ('A02'), ('A03'), ('A04'), ('B01'), ('B02'), ('B03'), ('B04'),
('C01'), ('C02'), ('C03'), ('C04'), ('D01'), ('D02'), ('D03'), ('D04');

INSERT INTO seats (bus_id, seat_number, status)
SELECT b.bus_id, n.seat_number, 'ACTIVE'
FROM demo_fleet f
JOIN buses b ON b.license_plate = f.fixture_key
CROSS JOIN demo_seat_numbers n
WHERE NOT EXISTS (SELECT 1 FROM seats se WHERE se.bus_id = b.bus_id AND se.seat_number = n.seat_number);

CREATE TEMPORARY TABLE demo_departures AS
WITH RECURSIVE days AS (
    SELECT @demo_start_date AS departure_day
    UNION ALL
    SELECT departure_day + INTERVAL 1 DAY FROM days WHERE departure_day < @demo_end_date
),
slots AS (
    SELECT departure_day, MOD(DATEDIFF(departure_day, '2020-01-01'), 4) AS phase,
           c.*, direction.is_return, extra.is_extra
    FROM days
    CROSS JOIN demo_corridors c
    CROSS JOIN (SELECT 0 AS is_return UNION ALL SELECT 1) direction
    CROSS JOIN (SELECT 0 AS is_extra UNION ALL SELECT 1) extra
    WHERE extra.is_extra = 0 OR MOD(DATEDIFF(departure_day, '2020-01-01'), 4) = direction.is_return
),
candidates AS (
    SELECT CONCAT('DEMO-ROLL-', departure_day, '-', corridor, '-', is_return, '-', is_extra) AS gate,
           IF(is_return = 1, inbound, outbound) AS route_code,
           IF(is_return = 1, inbound_depot, 'DEMO-SGN') AS depot_code,
           CONCAT('DEMO-ROLL-', corridor, '-', IF(is_extra = 1, 3, 1 + MOD(phase + is_return, 2))) AS license_plate,
           TIMESTAMP(departure_day, IF(is_extra = 1, '17:30:00', departure_local)) AS departure_at,
           duration_minutes
    FROM slots
)
SELECT gate, route_code, depot_code, license_plate, duration_minutes,
       CASE
           WHEN DATE(departure_at) = @demo_start_date AND departure_at <= @demo_now
           THEN TIMESTAMP(@demo_start_date, '23:45:00')
           ELSE departure_at
       END AS departure_at
FROM candidates
WHERE DATE(departure_at) > @demo_start_date OR @demo_now < TIMESTAMP(@demo_start_date, '23:45:00');

-- The gate identifies a slot by departure day, direction and departure number.
-- Existing trips keep their original times, inventory and bookings across reruns.
CREATE TEMPORARY TABLE demo_refresh_plan AS
SELECT t.gate, r.route_id, b.bus_id, d.driver_id, depot.depot_id,
       t.departure_at - INTERVAL 7 HOUR AS departure_at,
       t.departure_at - INTERVAL 7 HOUR + INTERVAL t.duration_minutes MINUTE AS arrival_at, r.base_price,
       (SELECT COUNT(*) FROM seats se WHERE se.bus_id = b.bus_id AND se.status = 'ACTIVE') AS available_count
FROM demo_departures t
JOIN routes r ON r.code = t.route_code AND r.status = 'ACTIVE'
JOIN buses b ON b.license_plate = t.license_plate AND b.status = 'ACTIVE'
JOIN drivers d ON d.driver_id = b.driver_id AND d.status = 'ACTIVE'
JOIN depots depot ON depot.code = t.depot_code AND depot.status = 'ACTIVE'
WHERE b.registration_expiry >= DATE(t.departure_at)
  AND b.inspection_expiry >= DATE(t.departure_at)
  AND b.insurance_expiry >= DATE(t.departure_at)
  AND d.license_expiry >= DATE(t.departure_at)
  AND NOT EXISTS (
      SELECT 1 FROM driver_leaves l
      WHERE l.driver_id = d.driver_id AND l.status = 'APPROVED'
        AND l.from_date <= DATE(t.departure_at + INTERVAL t.duration_minutes MINUTE)
        AND l.to_date >= DATE(t.departure_at)
  );

INSERT INTO demo_refresh_checks (missing_resources)
SELECT (SELECT COUNT(*) FROM demo_departures) - COUNT(*)
FROM demo_refresh_plan WHERE available_count > 0;

CREATE TEMPORARY TABLE demo_new_trips AS
SELECT p.* FROM demo_refresh_plan p
WHERE NOT EXISTS (SELECT 1 FROM schedules s WHERE s.boarding_gate = p.gate);

INSERT INTO demo_refresh_checks (conflicts)
SELECT COUNT(*)
FROM demo_new_trips p
JOIN schedules s ON s.departure_time < p.arrival_at AND s.arrival_time > p.departure_at
WHERE s.status NOT IN ('CANCELLED', 'ARRIVED', 'COMPLETED')
  AND (s.bus_id = p.bus_id OR EXISTS (
      SELECT 1 FROM trip_crew_assignments c WHERE c.schedule_id = s.schedule_id AND c.driver_id = p.driver_id
  ));

INSERT INTO demo_refresh_checks (conflicts)
SELECT COUNT(*) FROM (
    SELECT departure_at,
           MAX(arrival_at) OVER (PARTITION BY bus_id ORDER BY departure_at, gate ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS previous_bus_arrival,
           MAX(arrival_at) OVER (PARTITION BY driver_id ORDER BY departure_at, gate ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS previous_driver_arrival
    FROM demo_new_trips
) t WHERE departure_at < previous_bus_arrival OR departure_at < previous_driver_arrival;

INSERT INTO schedules (route_id, bus_id, departure_time, arrival_time, available_seats, status, depot_id, boarding_gate, version)
SELECT route_id, bus_id, departure_at, arrival_at, available_count, 'OPEN_FOR_SALE', depot_id, gate, 0
FROM demo_new_trips
ORDER BY departure_at, gate;

INSERT INTO trip_crew_assignments (schedule_id, driver_id, role)
SELECT s.schedule_id, t.driver_id, 'PRIMARY_DRIVER'
FROM demo_new_trips t JOIN schedules s ON s.boarding_gate = t.gate;

INSERT INTO trip_seat_inventory (schedule_id, seat_id, status, price_snapshot)
SELECT s.schedule_id, se.seat_id, IF(se.status = 'ACTIVE', 'AVAILABLE', 'BLOCKED'), t.base_price
FROM demo_new_trips t
JOIN schedules s ON s.boarding_gate = t.gate
JOIN seats se ON se.bus_id = s.bus_id;

COMMIT;
DO RELEASE_LOCK(CONCAT(DATABASE(), ':demo-schedules'));

SELECT COUNT(*) AS inserted_trips FROM demo_new_trips;
SELECT r.code, r.start_point, r.end_point, COUNT(*) AS open_demo_trips,
       MIN(s.departure_time) + INTERVAL 7 HOUR AS first_departure_vn,
       MAX(s.departure_time) + INTERVAL 7 HOUR AS last_departure_vn
FROM demo_departures t
JOIN schedules s ON s.boarding_gate = t.gate
JOIN routes r ON r.route_id = s.route_id
WHERE s.status = 'OPEN_FOR_SALE' AND s.departure_time > @demo_now_utc
GROUP BY r.route_id, r.code, r.start_point, r.end_point
ORDER BY r.start_point, r.end_point;
