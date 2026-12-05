-- Destructive rollback; execute only after backup and after confirming the new tables contain no production data.
DROP TABLE IF EXISTS bus_documents;
DROP TABLE IF EXISTS vehicle_expenses;
DROP TABLE IF EXISTS maintenance_items;
DROP TABLE IF EXISTS maintenance_work_orders;
DROP TABLE IF EXISTS vendors;
ALTER TABLE buses DROP FOREIGN KEY fk_buses_current_depot;
ALTER TABLE buses DROP COLUMN version, DROP COLUMN insurance_expiry, DROP COLUMN inspection_expiry,
  DROP COLUMN registration_expiry, DROP COLUMN odometer_km, DROP COLUMN current_depot_id,
  DROP COLUMN manufacture_year, DROP COLUMN model_name, DROP COLUMN manufacturer;
