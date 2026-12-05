-- Destructive rollback: backup and export all route/trip operations data first.
DROP TABLE IF EXISTS trip_crew_assignments;DROP TABLE IF EXISTS service_patterns;DROP TABLE IF EXISTS route_stops;DROP TABLE IF EXISTS stops;
ALTER TABLE schedules DROP FOREIGN KEY fk_schedule_depot;
ALTER TABLE schedules DROP COLUMN version,DROP COLUMN cancellation_reason,DROP COLUMN boarding_gate,DROP COLUMN depot_id;
ALTER TABLE routes DROP INDEX uk_route_code;
ALTER TABLE routes DROP COLUMN row_version,DROP COLUMN effective_to,DROP COLUMN effective_from,DROP COLUMN version_number,DROP COLUMN status,DROP COLUMN code;
