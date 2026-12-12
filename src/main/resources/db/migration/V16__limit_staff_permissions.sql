-- Replace grants made by the former blanket joins for built-in staff roles.
-- Custom roles and their assignments are unaffected.
CREATE TEMPORARY TABLE operational_role_grants (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id)
);

INSERT INTO operational_role_grants (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r CROSS JOIN permissions p
WHERE
    (r.role_name = 'OPERATIONS_MANAGER' AND p.code IN (
        'dashboard.read','depot.read','depot.create','depot.update','depot.archive','fleet.read','fleet.manage',
        'driver.read','driver.manage','driver.schedule.manage','maintenance.read','maintenance.manage',
        'route.read','route.manage','trip.read','trip.create','trip.update','trip.cancel',
        'trip.inventory.read','trip.inventory.manage','trip.manifest.read','booking.read','booking.manage',
        'ticket.read','ticket.scan','report.read'
    ))
    OR (r.role_name = 'DEPOT_MANAGER' AND p.code IN (
        'depot.read','depot.update','fleet.read','fleet.manage','driver.read','driver.manage','driver.schedule.manage',
        'maintenance.read','maintenance.manage','route.read','trip.read','trip.create','trip.update','trip.cancel',
        'trip.inventory.read','trip.inventory.manage','trip.manifest.read','booking.read','booking.manage',
        'booking.counter.create','ticket.read','ticket.scan'
    ))
    OR (r.role_name = 'DISPATCHER' AND p.code IN (
        'depot.read','fleet.read','driver.read','route.read','trip.read','trip.create','trip.update',
        'trip.inventory.read','trip.manifest.read','ticket.read','ticket.scan'
    ))
    OR (r.role_name = 'CASHIER' AND p.code IN (
        'depot.read','trip.read','trip.inventory.read','booking.read','booking.manage','booking.counter.create',
        'ticket.read','ticket.issue','customer.read','customer.pii.read'
    ))
    OR (r.role_name = 'ACCOUNTANT' AND p.code IN (
        'dashboard.read','finance.read','finance.refund','finance.reconcile','report.read','report.export'
    ))
    OR (r.role_name = 'CUSTOMER_SUPPORT' AND p.code IN (
        'customer.read','customer.manage','customer.pii.read','support.read','support.manage','booking.read','ticket.read'
    ))
    OR (r.role_name = 'FLEET_MAINTENANCE' AND p.code IN (
        'depot.read','fleet.read','fleet.manage','maintenance.read','maintenance.manage'
    ))
    OR (r.role_name = 'AUDITOR' AND p.code IN ('audit.read','report.read','report.export'));

DELETE rp FROM role_permissions rp
JOIN roles r ON r.role_id = rp.role_id
LEFT JOIN operational_role_grants allowed
    ON allowed.role_id = rp.role_id AND allowed.permission_id = rp.permission_id
WHERE r.role_name IN (
    'OPERATIONS_MANAGER','DEPOT_MANAGER','DISPATCHER','CASHIER','ACCOUNTANT','CUSTOMER_SUPPORT','FLEET_MAINTENANCE','AUDITOR'
) AND allowed.role_id IS NULL;

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT role_id, permission_id FROM operational_role_grants;

DROP TEMPORARY TABLE operational_role_grants;
