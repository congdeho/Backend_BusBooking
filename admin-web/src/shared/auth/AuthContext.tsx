import { useQueryClient } from '@tanstack/react-query';
import { createContext, useContext, useEffect, useMemo, useState, type PropsWithChildren } from 'react';
import { api } from '../api/client';

export type AdminUser = { userId: number; fullName: string; email: string; role: string; roles?: string[]; permissions: string[]; depotIds?: number[] };
type AuthState = { user: AdminUser | null; authenticated: boolean; login(email: string, password: string): Promise<void>; logout(): void };
const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: PropsWithChildren) {
  const cache = useQueryClient();
  const [user, setUser] = useState<AdminUser | null>(() => {
    const raw = localStorage.getItem('admin_user');
    return raw ? JSON.parse(raw) : null;
  });

  useEffect(() => {
    const expire = () => { cache.clear(); setUser(null); localStorage.removeItem('admin_user'); };
    window.addEventListener('admin-session-expired', expire);
    return () => window.removeEventListener('admin-session-expired', expire);
  }, [cache]);

  async function login(email: string, password: string) {
    const { data } = await api.post('/api/auth/login', { email, password });
    localStorage.setItem('admin_access_token', data.token);
    try {
      const session = (await api.get('/api/admin/v1/session')).data;
      const nextUser: AdminUser = { userId: session.userId, fullName: session.fullName, email: session.email, role: session.roles[0] ?? data.role, roles: session.roles, permissions: session.permissions ?? [], depotIds: session.depotIds ?? [] };
      cache.clear();
      localStorage.setItem('admin_user', JSON.stringify(nextUser));
      setUser(nextUser);
    } catch (error) {
      localStorage.removeItem('admin_access_token');
      localStorage.removeItem('admin_user');
      setUser(null);
      throw error;
    }
  }

  function logout() {
    cache.clear();
    localStorage.removeItem('admin_access_token');
    localStorage.removeItem('admin_user');
    setUser(null);
  }

  const value = useMemo(() => ({ user, authenticated: Boolean(user && localStorage.getItem('admin_access_token')), login, logout }), [user]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
