SELECT COUNT(*) AS invalid_route_stop_order FROM route_stops WHERE sequence_number < 1;
SELECT COUNT(*) AS invalid_trip_times FROM schedules WHERE arrival_time <= departure_time;
SELECT bus_id, COUNT(*) overlapping_pairs FROM schedules a JOIN schedules b USING(bus_id) WHERE a.schedule_id < b.schedule_id AND a.status NOT IN('CANCELLED','ARRIVED','COMPLETED') AND b.status NOT IN('CANCELLED','ARRIVED','COMPLETED') AND a.departure_time < b.arrival_time AND a.arrival_time > b.departure_time GROUP BY bus_id;
SELECT COUNT(*) AS orphan_crew FROM trip_crew_assignments c LEFT JOIN schedules s ON s.schedule_id=c.schedule_id LEFT JOIN drivers d ON d.driver_id=c.driver_id WHERE s.schedule_id IS NULL OR d.driver_id IS NULL;
