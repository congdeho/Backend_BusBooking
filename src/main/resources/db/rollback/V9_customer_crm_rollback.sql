-- Run only after exporting CRM data and disabling the customer CRM feature.
DELETE rp FROM role_permissions rp JOIN permissions p ON p.permission_id=rp.permission_id WHERE p.module='customer';
DELETE FROM permissions WHERE code IN ('customer.read','customer.manage','customer.pii.read','customer.export');
DROP TABLE IF EXISTS customer_consents;
DROP TABLE IF EXISTS customer_tag_assignments;
DROP TABLE IF EXISTS customer_tags;
DROP TABLE IF EXISTS customer_notes;
DROP TABLE IF EXISTS customer_profiles;
ALTER TABLE users DROP COLUMN version;
