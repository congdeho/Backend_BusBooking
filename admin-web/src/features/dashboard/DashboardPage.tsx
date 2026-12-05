import { Alert, Badge, Card, Col, Empty, List, Progress, Row, Select, Skeleton, Space, Statistic, Table, Tag, Typography } from 'antd';
import { AlertOutlined, CarOutlined, DollarOutlined, ScheduleOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../shared/api/client';

type Summary = { totalRevenue: number; totalBookings: number; totalTickets: number; activeTrips: number; availableBuses: number; availableDrivers: number };
type Revenue = { date: string; amount: number; transactions: number };
type Occupancy = { totalSeats: number; bookedSeats: number; heldSeats: number; blockedSeats: number; occupancyRate: number };
type Performance = { route: string; trips: number; totalSeats: number; bookedSeats: number; occupancyRate: number };
type DashboardAlert = { type: string; severity: 'WARNING' | 'CRITICAL' | 'INFO'; title: string; detail: string; resourceType: string; resourceId: number };
type Alerts = { content: DashboardAlert[]; total: number };

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });

export function DashboardPage() {
  const [days, setDays] = useState(14);
  const summary = useQuery({ queryKey: ['dashboard-summary'], queryFn: async () => (await api.get<Summary>('/api/admin/v1/dashboard/summary')).data });
  const revenue = useQuery({ queryKey: ['dashboard-revenue', days], queryFn: async () => (await api.get<Revenue[]>('/api/admin/v1/dashboard/revenue', { params: { days } })).data });
  const occupancy = useQuery({ queryKey: ['dashboard-occupancy'], queryFn: async () => (await api.get<Occupancy>('/api/admin/v1/dashboard/occupancy')).data });
  const performance = useQuery({ queryKey: ['dashboard-performance'], queryFn: async () => (await api.get<Performance[]>('/api/admin/v1/dashboard/trip-performance')).data });
  const alerts = useQuery({ queryKey: ['dashboard-alerts'], queryFn: async () => (await api.get<Alerts>('/api/admin/v1/dashboard/alerts')).data });
  const loading = summary.isLoading || revenue.isLoading || occupancy.isLoading || performance.isLoading || alerts.isLoading;
  const failed = summary.isError || revenue.isError || occupancy.isError || performance.isError || alerts.isError;
  const maxRevenue = Math.max(...(revenue.data?.map(item => Number(item.amount)) ?? [1]), 1);

  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Tổng quan vận hành</Typography.Title><Typography.Text type="secondary">Doanh thu, lấp đầy và cảnh báo cần xử lý trong một màn hình</Typography.Text></div><Select value={days} onChange={setDays} options={[{ value: 7, label: '7 ngày' }, { value: 14, label: '14 ngày' }, { value: 30, label: '30 ngày' }]} /></div>
    {failed && <Alert type="error" showIcon message="Không thể tải đầy đủ dashboard" description="Hãy thử tải lại trang hoặc kiểm tra trạng thái backend." style={{ marginBottom: 16 }} />}
    {loading ? <Skeleton active /> : <>
      <Row className="dashboard-grid" gutter={[16, 16]}>
        <Col xs={24} sm={12} xl={8}><Card><Statistic prefix={<DollarOutlined />} title="Doanh thu thành công" value={money.format(summary.data?.totalRevenue ?? 0)} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<ScheduleOutlined />} title="Booking" value={summary.data?.totalBookings ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<UserOutlined />} title="Vé" value={summary.data?.totalTickets ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<CarOutlined />} title="Xe khả dụng" value={summary.data?.availableBuses ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<TeamOutlined />} title="Tài xế" value={summary.data?.availableDrivers ?? 0} /></Card></Col>
      </Row>
      <Row className="dashboard-row" gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} xl={15}><Card className="dashboard-card dashboard-revenue-card" title={`Doanh thu ${days} ngày gần nhất`}>
          <div className="dashboard-revenue-chart">
            {revenue.data?.map(item => <div className="dashboard-revenue-bar" key={item.date} title={`${item.date}: ${money.format(item.amount)}`}>
              <div className="revenue-transactions">{item.transactions || ''}</div>
              <div style={{ height: 150, display: 'flex', alignItems: 'end' }}><div style={{ width: '100%', minHeight: item.amount ? 5 : 2, height: `${Math.max(2, Number(item.amount) / maxRevenue * 100)}%`, borderRadius: '6px 6px 2px 2px', background: item.amount ? 'linear-gradient(180deg,#16a36a,#0f766e)' : '#e2e8f0' }} /></div>
              <div className="revenue-date">{item.date.slice(5).split('-').reverse().join('/')}</div>
            </div>)}
          </div>
        </Card></Col>
        <Col xs={24} xl={9}><Card className="dashboard-card" title="Tỷ lệ lấp đầy" extra={<Badge status="processing" text={`${summary.data?.activeTrips ?? 0} chuyến hoạt động`} />}>
          <div style={{ textAlign: 'center', padding: '8px 0 16px' }}><Progress type="dashboard" percent={Number(occupancy.data?.occupancyRate ?? 0)} strokeColor="#14875f" /></div>
          <Row gutter={12}><Col span={6}><Statistic title="Tổng ghế" value={occupancy.data?.totalSeats ?? 0} /></Col><Col span={6}><Statistic title="Đã bán" value={occupancy.data?.bookedSeats ?? 0} /></Col><Col span={6}><Statistic title="Đang giữ" value={occupancy.data?.heldSeats ?? 0} /></Col><Col span={6}><Statistic title="Đã chặn" value={occupancy.data?.blockedSeats ?? 0} /></Col></Row>
        </Card></Col>
      </Row>
      <Row className="dashboard-row" gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} xl={15}><Card className="dashboard-card dashboard-performance-card" title="Hiệu suất theo tuyến"><Table rowKey="route" size="small" pagination={false} dataSource={performance.data} locale={{ emptyText: <Empty description="Chưa có dữ liệu tồn kho ghế" /> }} columns={[{ title: 'Tuyến', dataIndex: 'route' }, { title: 'Chuyến', dataIndex: 'trips', width: 85 }, { title: 'Ghế bán / tổng', render: (_, item) => `${item.bookedSeats}/${item.totalSeats}`, width: 120 }, { title: 'Lấp đầy', dataIndex: 'occupancyRate', width: 170, render: value => <Progress percent={Number(value)} size="small" /> }]} /></Card></Col>
        <Col xs={24} xl={9}><Card className="dashboard-card" title={<Space><AlertOutlined />Cảnh báo vận hành</Space>} extra={<Tag color={alerts.data?.total ? 'orange' : 'green'}>{alerts.data?.total ?? 0}</Tag>}>
          <List dataSource={alerts.data?.content} locale={{ emptyText: <Empty description="Không có cảnh báo cần xử lý" /> }} renderItem={item => <List.Item><List.Item.Meta avatar={<Badge status={item.severity === 'CRITICAL' ? 'error' : item.severity === 'WARNING' ? 'warning' : 'processing'} />} title={item.title} description={item.detail} /></List.Item>} />
        </Card></Col>
      </Row>
    </>}
  </>;
}
