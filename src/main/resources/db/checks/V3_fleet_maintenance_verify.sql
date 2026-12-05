-- Run after V3. All result counts should be zero unless explicitly noted.
SELECT COUNT(*) AS buses_with_invalid_odometer FROM buses WHERE odometer_km < 0;
SELECT COUNT(*) AS orphan_work_orders FROM maintenance_work_orders w LEFT JOIN buses b ON b.bus_id=w.bus_id WHERE b.bus_id IS NULL;
SELECT COUNT(*) AS invalid_work_order_costs FROM maintenance_work_orders WHERE total_cost < 0;
SELECT COUNT(*) AS fleet_rows FROM buses;
SELECT COALESCE(SUM(total_cost),0) AS maintenance_total FROM maintenance_work_orders;
