import type { AdminUser } from './AuthContext';

const globalPermissions = new Set(['dashboard', 'finance', 'report', 'rbac', 'settings', 'audit']);

export function isGlobalAdmin(user: AdminUser | null) {
  return !!user && [user.role, ...(user.roles ?? [])].some(role => role === 'ADMIN' || role === 'SUPER_ADMIN');
}

export function hasPermission(user: AdminUser | null, permission: string) {
  return isGlobalAdmin(user) || !!user && user.permissions.includes(permission)
    && (!user.depotIds?.length || !globalPermissions.has(permission.split('.')[0]));
}
