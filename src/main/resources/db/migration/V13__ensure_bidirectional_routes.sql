-- Every sellable route must have a matching return direction.
-- Reverse routes inherit the commercial data of their outbound counterpart.
INSERT INTO routes(
    code, start_point, end_point, distance_km, base_price, original_price,
    estimated_time, status, version_number, effective_from, row_version
)
SELECT
    CONCAT('REV-', outbound.code),
    outbound.end_point,
    outbound.start_point,
    outbound.distance_km,
    outbound.base_price,
    outbound.original_price,
    outbound.estimated_time,
    outbound.status,
    1,
    CURRENT_DATE,
    0
FROM routes outbound
WHERE outbound.status = 'ACTIVE'
  AND outbound.code IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM routes inbound
      WHERE LOWER(TRIM(inbound.start_point)) = LOWER(TRIM(outbound.end_point))
        AND LOWER(TRIM(inbound.end_point)) = LOWER(TRIM(outbound.start_point))
        AND inbound.status = 'ACTIVE'
  )
  AND NOT EXISTS (
      SELECT 1 FROM routes duplicate_code
      WHERE duplicate_code.code = CONCAT('REV-', outbound.code)
  );

-- Give every generated return route a future departure. Reuse the outbound
-- trip duration and bus so its timetable and seat map remain demo-ready.
INSERT INTO schedules(
    route_id, bus_id, departure_time, arrival_time,
    available_seats, status, version
)
SELECT
    return_route.route_id,
    outbound_schedule.bus_id,
    DATE_ADD(
        DATE_ADD(CURRENT_DATE, INTERVAL (3 + MOD(return_route.route_id, 7)) DAY),
        INTERVAL 16 HOUR
    ),
    DATE_ADD(
        DATE_ADD(
            DATE_ADD(CURRENT_DATE, INTERVAL (3 + MOD(return_route.route_id, 7)) DAY),
            INTERVAL 16 HOUR
        ),
        INTERVAL TIMESTAMPDIFF(MINUTE, outbound_schedule.departure_time, outbound_schedule.arrival_time) MINUTE
    ),
    bus.total_seats,
    'OPEN_FOR_SALE',
    0
FROM routes return_route
JOIN routes outbound_route
  ON return_route.code = CONCAT('REV-', outbound_route.code)
JOIN schedules outbound_schedule
  ON outbound_schedule.schedule_id = (
      SELECT MIN(candidate.schedule_id)
      FROM schedules candidate
      WHERE candidate.route_id = outbound_route.route_id
        AND candidate.departure_time > CURRENT_TIMESTAMP
  )
JOIN buses bus ON bus.bus_id = outbound_schedule.bus_id
WHERE NOT EXISTS (
    SELECT 1
    FROM schedules existing_schedule
    WHERE existing_schedule.route_id = return_route.route_id
      AND existing_schedule.departure_time > CURRENT_TIMESTAMP
);

INSERT IGNORE INTO trip_seat_inventory(
    schedule_id, seat_id, status, price_snapshot, booking_id
)
SELECT
    schedule.schedule_id,
    seat.seat_id,
    'AVAILABLE',
    CAST(route.base_price AS DECIMAL(19,2)),
    NULL
FROM schedules schedule
JOIN routes route ON route.route_id = schedule.route_id
JOIN seats seat ON seat.bus_id = schedule.bus_id
WHERE route.code LIKE 'REV-%';
