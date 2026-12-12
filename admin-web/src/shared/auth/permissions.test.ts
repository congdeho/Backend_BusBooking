import { expect, test } from 'vitest';
import type { AdminUser } from './AuthContext';
import { hasPermission } from './permissions';

const operator: AdminUser = {
  userId: 1, email: 'operator@example.test', fullName: 'Điều hành viên',
  role: 'CUSTOM_DISPATCH', roles: ['CUSTOM_DISPATCH'],
  permissions: ['trip.read', 'report.read'], depotIds: [2],
};

test('allows operational permissions for a custom employee role', () => {
  expect(hasPermission(operator, 'trip.read')).toBe(true);
  expect(hasPermission(operator, 'trip.cancel')).toBe(false);
});

test('requires global scope for system-wide reports', () => {
  expect(hasPermission(operator, 'report.read')).toBe(false);
  expect(hasPermission({ ...operator, depotIds: [] }, 'report.read')).toBe(true);
});

test('honors the admin role even when it is not the first assigned role', () => {
  expect(hasPermission({ ...operator, roles: ['CUSTOM_DISPATCH', 'ADMIN'] }, 'trip.cancel')).toBe(true);
});
