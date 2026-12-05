-- Run after V4. All invalid/orphan counts should be zero.
SELECT COUNT(*) AS invalid_shifts FROM driver_shifts WHERE ends_at <= starts_at;
SELECT COUNT(*) AS invalid_leaves FROM driver_leaves WHERE to_date < from_date;
SELECT COUNT(*) AS orphan_shifts FROM driver_shifts s LEFT JOIN drivers d ON d.driver_id=s.driver_id WHERE d.driver_id IS NULL;
SELECT COUNT(*) AS expired_active_drivers FROM drivers WHERE status='ACTIVE' AND license_expiry < CURRENT_DATE;
SELECT status, COUNT(*) AS driver_count FROM drivers GROUP BY status;
