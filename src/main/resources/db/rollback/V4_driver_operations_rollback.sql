-- Destructive rollback; execute only after backup and after exporting driver operations data.
DROP TABLE IF EXISTS driver_documents;
DROP TABLE IF EXISTS driver_shifts;
DROP TABLE IF EXISTS driver_leaves;
ALTER TABLE drivers DROP FOREIGN KEY fk_driver_primary_depot;
ALTER TABLE drivers DROP COLUMN version, DROP COLUMN updated_at, DROP COLUMN primary_depot_id,
  DROP COLUMN email, DROP COLUMN license_expiry, DROP COLUMN license_class;
