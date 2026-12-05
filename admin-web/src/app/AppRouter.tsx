import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '../shared/auth/AuthContext';
import { AdminLayout } from './AdminLayout';
import { LoginPage } from '../features/auth/LoginPage';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { DepotsPage } from '../features/depots/DepotsPage';
import { FleetPage } from '../features/fleet/FleetPage';
import { MaintenancePage } from '../features/maintenance/MaintenancePage';
import { DriversPage } from '../features/drivers/DriversPage';
import { RoutesPage } from '../features/routes/RoutesPage';
import { TripsPage } from '../features/trips/TripsPage';
import { BookingsPage } from '../features/bookings/BookingsPage';
import { TicketsPage } from '../features/tickets/TicketsPage';
import { CustomersPage } from '../features/customers/CustomersPage';
import { RbacPage } from '../features/rbac/RbacPage';
import { AuditPage } from '../features/audit/AuditPage';
import { PromotionsPage } from '../features/promotions/PromotionsPage';
import { FinancePage } from '../features/finance/FinancePage';
import { SupportPage } from '../features/support/SupportPage';
import { ReportsPage } from '../features/reports/ReportsPage';
import { SettingsPage } from '../features/settings/SettingsPage';

export function AppRouter() {
  const { authenticated } = useAuth();
  return <Routes>
    <Route path="/login" element={authenticated ? <Navigate to="/" /> : <LoginPage />} />
    <Route element={authenticated ? <AdminLayout /> : <Navigate to="/login" replace />}>
      <Route index element={<DashboardPage />} />
      <Route path="depots" element={<DepotsPage />} />
      <Route path="fleet" element={<FleetPage />} />
      <Route path="maintenance" element={<MaintenancePage />} />
      <Route path="drivers" element={<DriversPage />} />
      <Route path="routes" element={<RoutesPage />} />
      <Route path="trips" element={<TripsPage />} />
      <Route path="bookings" element={<BookingsPage />} />
      <Route path="tickets" element={<TicketsPage />} />
      <Route path="customers" element={<CustomersPage />} />
      <Route path="rbac" element={<RbacPage />} />
      <Route path="audit" element={<AuditPage />} />
      <Route path="finance" element={<FinancePage />} />
      <Route path="promotions" element={<PromotionsPage />} />
      <Route path="support" element={<SupportPage />} />
      <Route path="reports" element={<ReportsPage />} />
      <Route path="settings" element={<SettingsPage />} />
    </Route>
    <Route path="*" element={<Navigate to={authenticated ? '/' : '/login'} replace />} />
  </Routes>;
}
