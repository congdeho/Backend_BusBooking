CALL add_column_if_missing('routes', 'original_price', 'DOUBLE NULL');

INSERT INTO routes(code, start_point, end_point, distance_km, base_price, original_price, estimated_time, status, version_number, effective_from, row_version)
SELECT 'SG-PR', 'TP.HCM', 'Phan Rang', 350, 200000, 240000, '6 giờ', 'ACTIVE', 1, CURRENT_DATE, 0
WHERE NOT EXISTS (SELECT 1 FROM routes WHERE code = 'SG-PR');

INSERT INTO routes(code, start_point, end_point, distance_km, base_price, original_price, estimated_time, status, version_number, effective_from, row_version)
SELECT 'SG-VT', 'TP.HCM', 'Vũng Tàu', 95, 120000, NULL, '2 giờ 30 phút', 'ACTIVE', 1, CURRENT_DATE, 0
WHERE NOT EXISTS (SELECT 1 FROM routes WHERE code = 'SG-VT');

INSERT INTO routes(code, start_point, end_point, distance_km, base_price, original_price, estimated_time, status, version_number, effective_from, row_version)
SELECT 'SG-BMT', 'TP.HCM', 'Buôn Ma Thuột', 350, 270000, NULL, '7 giờ 30 phút', 'ACTIVE', 1, CURRENT_DATE, 0
WHERE NOT EXISTS (SELECT 1 FROM routes WHERE code = 'SG-BMT');

INSERT INTO routes(code, start_point, end_point, distance_km, base_price, original_price, estimated_time, status, version_number, effective_from, row_version)
SELECT 'SG-BT', 'TP.HCM', 'Bình Thuận', 200, 200000, NULL, '4 giờ', 'ACTIVE', 1, CURRENT_DATE, 0
WHERE NOT EXISTS (SELECT 1 FROM routes WHERE code = 'SG-BT');

-- Seed one bookable future departure for each new route so every destination can be demoed end-to-end.
INSERT INTO schedules(route_id, bus_id, departure_time, arrival_time, available_seats, status, version)
SELECT r.route_id, b.bus_id,
       DATE_ADD(DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY), INTERVAL 7 HOUR),
       DATE_ADD(DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY), INTERVAL
           CASE r.code WHEN 'SG-PR' THEN 13 WHEN 'SG-VT' THEN 10 WHEN 'SG-BMT' THEN 15 ELSE 11 END HOUR),
       b.total_seats, 'OPEN_FOR_SALE', 0
FROM routes r
JOIN buses b ON b.bus_id = (SELECT MIN(bus_id) FROM buses WHERE status = 'ACTIVE')
WHERE r.code IN ('SG-PR', 'SG-VT', 'SG-BMT', 'SG-BT')
  AND NOT EXISTS (
      SELECT 1 FROM schedules s
      WHERE s.route_id = r.route_id AND s.departure_time > CURRENT_TIMESTAMP
  );

INSERT IGNORE INTO trip_seat_inventory(schedule_id, seat_id, status, price_snapshot, booking_id)
SELECT sch.schedule_id, seat.seat_id, 'AVAILABLE', CAST(route.base_price AS DECIMAL(19,2)), NULL
FROM schedules sch
JOIN routes route ON route.route_id = sch.route_id
JOIN seats seat ON seat.bus_id = sch.bus_id
WHERE route.code IN ('SG-PR', 'SG-VT', 'SG-BMT', 'SG-BT');
