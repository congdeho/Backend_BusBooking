import { useState, type ReactNode } from 'react';
import {
  AppstoreOutlined,
  BankOutlined,
  BarChartOutlined,
  BellOutlined,
  BranchesOutlined,
  CarOutlined,
  CustomerServiceOutlined,
  DashboardOutlined,
  HistoryOutlined,
  HomeOutlined,
  IdcardOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  PercentageOutlined,
  QrcodeOutlined,
  SafetyCertificateOutlined,
  ScheduleOutlined,
  SettingOutlined,
  ShoppingCartOutlined,
  ToolOutlined,
  UserOutlined,
  WalletOutlined,
} from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import { Avatar, Badge, Breadcrumb, Button, Dropdown, Empty, Layout, List, Menu, Popover, Space, Spin, Tag, Typography, type MenuProps } from 'antd';
import { Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../shared/auth/AuthContext';
import { hasPermission } from '../shared/auth/permissions';
import { api } from '../shared/api/client';

const { Header, Sider, Content } = Layout;

type NavigationItem = {
  key: string;
  label: string;
  icon: ReactNode;
  permission: string | string[];
};

type NavigationGroup = {
  key: string;
  label: string;
  items: NavigationItem[];
};

type OperationalAlert = { type: string; severity: 'CRITICAL' | 'WARNING' | 'INFO'; title: string; detail: string; resourceType: string; resourceId?: number };
type AlertsResponse = { content: OperationalAlert[]; total: number };

const dashboardItem: NavigationItem = {
  key: '/',
  permission: 'dashboard.read',
  icon: <DashboardOutlined />,
  label: 'Tổng quan',
};

const navigationGroups: NavigationGroup[] = [
  {
    key: 'operations',
    label: 'Vận hành',
    items: [
      { key: '/depots', permission: 'depot.read', icon: <BankOutlined />, label: 'Bãi & chi nhánh' },
      { key: '/routes', permission: 'route.read', icon: <BranchesOutlined />, label: 'Tuyến & điểm dừng' },
      { key: '/trips', permission: 'trip.read', icon: <ScheduleOutlined />, label: 'Chuyến xe' },
    ],
  },
  {
    key: 'resources',
    label: 'Phương tiện & nhân sự',
    items: [
      { key: '/fleet', permission: 'fleet.read', icon: <CarOutlined />, label: 'Đội xe' },
      { key: '/maintenance', permission: 'maintenance.read', icon: <ToolOutlined />, label: 'Bảo trì' },
      { key: '/drivers', permission: 'driver.read', icon: <IdcardOutlined />, label: 'Tài xế & ca làm' },
    ],
  },
  {
    key: 'sales',
    label: 'Bán vé & khách hàng',
    items: [
      { key: '/bookings', permission: 'booking.read', icon: <ShoppingCartOutlined />, label: 'Đặt vé' },
      { key: '/tickets', permission: ['ticket.read', 'ticket.scan'], icon: <QrcodeOutlined />, label: 'Vé & lên xe' },
      { key: '/customers', permission: 'customer.read', icon: <UserOutlined />, label: 'Khách hàng' },
      { key: '/support', permission: 'support.read', icon: <CustomerServiceOutlined />, label: 'Hỗ trợ' },
    ],
  },
  {
    key: 'business',
    label: 'Tài chính & tăng trưởng',
    items: [
      { key: '/finance', permission: 'finance.read', icon: <WalletOutlined />, label: 'Tài chính' },
      { key: '/promotions', permission: 'promotion.read', icon: <PercentageOutlined />, label: 'Giá & khuyến mãi' },
      { key: '/reports', permission: ['report.read', 'report.export'], icon: <BarChartOutlined />, label: 'Báo cáo' },
    ],
  },
  {
    key: 'system',
    label: 'Hệ thống',
    items: [
      { key: '/rbac', permission: 'rbac.read', icon: <SafetyCertificateOutlined />, label: 'Nhân viên & quyền' },
      { key: '/audit', permission: 'audit.read', icon: <HistoryOutlined />, label: 'Nhật ký hệ thống' },
      { key: '/settings', permission: 'settings.read', icon: <SettingOutlined />, label: 'Cấu hình' },
    ],
  },
];

export function AdminLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [narrow, setNarrow] = useState(false);
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const can = (permission: string) => hasPermission(user, permission);
  const canAccess = (item: NavigationItem) =>
    (Array.isArray(item.permission) ? item.permission : [item.permission]).some(can);
  const groupedItems: MenuProps['items'] = navigationGroups
    .map((group) => ({
      key: group.key,
      type: 'group' as const,
      label: group.label,
      children: group.items.filter(canAccess),
    }))
    .filter((group) => group.children.length > 0);
  const menuItems: MenuProps['items'] = [canAccess(dashboardItem) ? dashboardItem : null, ...groupedItems];
  const firstPathSegment = location.pathname.split('/').filter(Boolean)[0];
  const selectedKey = firstPathSegment ? `/${firstPathSegment}` : '/';
  const currentGroup = navigationGroups.find((group) => group.items.some((item) => item.key === selectedKey));
  const currentItem = selectedKey === '/' ? dashboardItem : currentGroup?.items.find((item) => item.key === selectedKey);
  const accessDenied = currentItem && !canAccess(currentItem);
  const firstAllowedPath = navigationGroups.flatMap(group => group.items).find(canAccess)?.key;

  const alerts = useQuery({
    queryKey: ['dashboard-alerts'],
    enabled: can('dashboard.read'),
    queryFn: async () => (await api.get<AlertsResponse>('/api/admin/v1/dashboard/alerts')).data,
    refetchInterval: 60_000,
    staleTime: 30_000,
  });
  const alertPath = (item: OperationalAlert) => item.resourceType === 'Bus' ? '/fleet' : item.resourceType === 'Driver' ? '/drivers' : item.resourceType === 'Trip' ? '/trips' : '/';
  const alertPanel = <div className="header-alert-panel">
    <div className="header-alert-title"><span><strong>Thông báo vận hành</strong><small>Cập nhật tự động mỗi phút</small></span><Tag color={alerts.data?.total ? 'orange' : 'green'}>{alerts.data?.total ?? 0}</Tag></div>
    {alerts.isLoading ? <div className="header-alert-loading"><Spin size="small" /></div> : <List
      dataSource={alerts.data?.content.slice(0, 6)}
      locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có cảnh báo mới" /> }}
      renderItem={(item) => <List.Item><button type="button" className="header-alert-item" onClick={() => navigate(alertPath(item))}><Badge status={item.severity === 'CRITICAL' ? 'error' : item.severity === 'WARNING' ? 'warning' : 'processing'} /><span><strong>{item.title}</strong><small>{item.detail}</small></span></button></List.Item>}
    />}
    <Button type="link" block onClick={() => navigate('/')}>Xem dashboard vận hành</Button>
  </div>;

  return <Layout className="admin-shell">
    <Sider width={272} collapsedWidth={80} collapsed={collapsed} breakpoint="lg" theme="dark" className="admin-sider"
      onBreakpoint={(broken) => { setNarrow(broken); setCollapsed(broken); }}>
      <div className="brand">
        <span className="brand-mark"><AppstoreOutlined /></span>
        {!collapsed && <span className="brand-copy"><strong>BusBooking</strong><small>Admin Console</small></span>}
      </div>
      <Menu
        theme="dark"
        mode="inline"
        className="admin-menu"
        selectedKeys={[selectedKey]}
        items={menuItems}
        onClick={({ key }) => { navigate(key); if (narrow) setCollapsed(true); }}
      />
    </Sider>
    <Layout>
      <Header className="admin-header">
        <div className="admin-header-context">
          <Button
            className="sidebar-toggle"
            type="text"
            aria-label={collapsed ? 'Mở rộng thanh điều hướng' : 'Thu gọn thanh điều hướng'}
            icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
            onClick={() => setCollapsed(!collapsed)}
          />
          <Breadcrumb className="admin-breadcrumb" items={selectedKey === '/' ? [{ title: <><HomeOutlined /> Tổng quan</> }] : [{ title: currentGroup?.label }, { title: currentItem?.label }]} />
        </div>
        <div className="admin-header-actions">
          <Popover placement="bottomRight" trigger="click" content={alertPanel} arrow={false}>
            <Badge count={alerts.data?.total ?? 0} size="small" overflowCount={99}><Button className="header-notification-button" type="text" aria-label="Thông báo vận hành" icon={<BellOutlined />} /></Badge>
          </Popover>
          <Dropdown menu={{ items: [{ key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất', onClick: logout }] }}>
            <Space className="user-menu"><Avatar>{user?.fullName?.charAt(0)}</Avatar><span><Typography.Text strong>{user?.fullName}</Typography.Text><small>{user?.role}</small></span></Space>
          </Dropdown>
        </div>
      </Header>
      <Content className="admin-content">
        {accessDenied
          ? selectedKey === '/' && firstAllowedPath
            ? <Navigate to={firstAllowedPath} replace />
            : <Empty description="Tài khoản chưa có quyền truy cập mục này." />
          : <Outlet />}
      </Content>
    </Layout>
  </Layout>;
}
