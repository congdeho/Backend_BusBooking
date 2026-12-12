import { Alert, Badge, Card, Col, DatePicker, Empty, Input, List, Progress, Row, Skeleton, Space, Statistic, Table, Tag, Typography } from 'antd';
import { AlertOutlined, CarOutlined, DollarOutlined, ScheduleOutlined, SearchOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import dayjs, { type Dayjs } from 'dayjs';
import { api } from '../../shared/api/client';

type Summary = { totalRevenue: number; totalBookings: number; totalTickets: number; activeTrips: number; availableBuses: number; availableDrivers: number };
type Revenue = { date: string; amount: number; transactions: number };
type Occupancy = { totalSeats: number; bookedSeats: number; heldSeats: number; blockedSeats: number; occupancyRate: number };
type Performance = { routeId: number; route: string; trips: number; totalSeats: number; bookedSeats: number; occupancyRate: number };
type DashboardAlert = { type: string; severity: 'WARNING' | 'CRITICAL' | 'INFO'; title: string; detail: string; resourceType: string; resourceId: number };
type Alerts = { content: DashboardAlert[]; total: number };

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });

const vietnamDate = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' });
const maxRangeDays = 90;

function todayInVietnam() {
  return dayjs(vietnamDate.format(new Date()));
}

export function DashboardPage() {
  const today = todayInVietnam();
  const [range, setRange] = useState<[Dayjs, Dayjs]>(() => [today.subtract(13, 'day'), today]);
  const [rangeError, setRangeError] = useState(false);
  const [routeSearch, setRouteSearch] = useState('');
  const params = { fromDate: range[0].format('YYYY-MM-DD'), toDate: range[1].format('YYYY-MM-DD') };
  const summary = useQuery({ queryKey: ['dashboard-summary', params], queryFn: async () => (await api.get<Summary>('/api/admin/v1/dashboard/summary', { params })).data });
  const revenue = useQuery({ queryKey: ['dashboard-revenue', params], queryFn: async () => (await api.get<Revenue[]>('/api/admin/v1/dashboard/revenue', { params })).data });
  const occupancy = useQuery({ queryKey: ['dashboard-occupancy', params], queryFn: async () => (await api.get<Occupancy>('/api/admin/v1/dashboard/occupancy', { params })).data });
  const performance = useQuery({ queryKey: ['dashboard-performance', params], queryFn: async () => (await api.get<Performance[]>('/api/admin/v1/dashboard/trip-performance', { params })).data });
  const alerts = useQuery({ queryKey: ['dashboard-alerts'], queryFn: async () => (await api.get<Alerts>('/api/admin/v1/dashboard/alerts')).data });
  const loading = summary.isLoading || revenue.isLoading || occupancy.isLoading || performance.isLoading || alerts.isLoading;
  const failed = summary.isError || revenue.isError || occupancy.isError || performance.isError || alerts.isError;
  const maxRevenue = Math.max(...(revenue.data?.map(item => Number(item.amount)) ?? [1]), 1);

  const routes = performance.data?.filter(item =>
    item.route.toLocaleLowerCase('vi').includes(routeSearch.trim().toLocaleLowerCase('vi'))
  );

  return <>
    <div className="page-heading dashboard-heading">
      <div>
        <Typography.Title level={2}>Tổng quan vận hành</Typography.Title>
        <Typography.Text type="secondary">Doanh thu và hiệu suất theo kỳ</Typography.Text>
      </div>
      <div className="dashboard-date-filter">
        <label htmlFor="dashboard-from-date">Khoảng thống kê</label>
        <DatePicker.RangePicker
          id={{ start: 'dashboard-from-date', end: 'dashboard-to-date' }}
          value={range}
          allowClear={false}
          placeholder={['Từ ngày', 'Đến ngày']}
          format="DD/MM/YYYY"
          status={rangeError ? 'error' : undefined}
          presets={[
            { label: '7 ngày gần nhất', value: [today.subtract(6, 'day'), today] },
            { label: '14 ngày gần nhất', value: [today.subtract(13, 'day'), today] },
            { label: '30 ngày gần nhất', value: [today.subtract(29, 'day'), today] },
            { label: '7 ngày từ hôm nay', value: [today, today.add(6, 'day')] },
          ]}
          onChange={next => {
            if (!next?.[0] || !next[1]) return;
            const tooLong = next[1].diff(next[0], 'day') >= maxRangeDays;
            setRangeError(tooLong);
            if (!tooLong) setRange([next[0], next[1]]);
          }}
        />
        {rangeError && <Typography.Text type="danger" role="alert">Chọn khoảng thời gian tối đa 90 ngày.</Typography.Text>}
      </div>
    </div>
    {failed && <Alert type="error" showIcon message="Không thể tải đầy đủ thống kê" description="Hãy thử tải lại trang hoặc kiểm tra trạng thái backend." style={{ marginBottom: 16 }} />}
    {loading ? <Skeleton active /> : <>
      <Row className="dashboard-grid" gutter={[16, 16]}>
        <Col xs={24} sm={12} xl={8}><Card><Statistic prefix={<DollarOutlined />} title="Doanh thu thành công" value={money.format(summary.data?.totalRevenue ?? 0)} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<ScheduleOutlined />} title="Đơn đặt vé" value={summary.data?.totalBookings ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<UserOutlined />} title="Vé" value={summary.data?.totalTickets ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<CarOutlined />} title="Xe hoạt động hiện tại" value={summary.data?.availableBuses ?? 0} /></Card></Col>
        <Col xs={24} sm={12} xl={4}><Card><Statistic prefix={<TeamOutlined />} title="Tài xế hoạt động hiện tại" value={summary.data?.availableDrivers ?? 0} /></Card></Col>
      </Row>
      <Row className="dashboard-row" gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} xl={15}><Card className="dashboard-card dashboard-revenue-card" title="Doanh thu theo ngày">
          <div className="dashboard-revenue-chart">
            {revenue.data?.map(item => <div className="dashboard-revenue-bar" key={item.date} title={`${item.date}: ${money.format(item.amount)}`}>
              <div className="revenue-transactions">{item.transactions || ''}</div>
              <div style={{ height: 150, display: 'flex', alignItems: 'end' }}><div style={{ width: '100%', minHeight: item.amount ? 5 : 2, height: `${Math.max(2, Number(item.amount) / maxRevenue * 100)}%`, borderRadius: '6px 6px 2px 2px', background: item.amount ? 'linear-gradient(180deg,#16a36a,#0f766e)' : '#e2e8f0' }} /></div>
              <div className="revenue-date">{item.date.slice(5).split('-').reverse().join('/')}</div>
            </div>)}
          </div>
        </Card></Col>
        <Col xs={24} xl={9}><Card className="dashboard-card" title="Tỷ lệ lấp đầy theo ngày khởi hành" extra={<Badge status="processing" text={`${summary.data?.activeTrips ?? 0} chuyến hoạt động`} />}>
          <div style={{ textAlign: 'center', padding: '8px 0 16px' }}><Progress type="dashboard" percent={Number(occupancy.data?.occupancyRate ?? 0)} strokeColor="#14875f" /></div>
          <Row gutter={12}><Col span={6}><Statistic title="Tổng ghế" value={occupancy.data?.totalSeats ?? 0} /></Col><Col span={6}><Statistic title="Đã bán" value={occupancy.data?.bookedSeats ?? 0} /></Col><Col span={6}><Statistic title="Đang giữ" value={occupancy.data?.heldSeats ?? 0} /></Col><Col span={6}><Statistic title="Đã chặn" value={occupancy.data?.blockedSeats ?? 0} /></Col></Row>
        </Card></Col>
      </Row>
      <Row className="dashboard-row" gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} xl={15}>
          <Card className="dashboard-card dashboard-performance-card" title="Hiệu suất theo tuyến">
            <Input
              prefix={<SearchOutlined />}
              aria-label="Tìm tuyến trong bảng hiệu suất"
              placeholder="Tìm theo tên tuyến"
              allowClear
              value={routeSearch}
              onChange={event => setRouteSearch(event.target.value)}
              className="dashboard-route-search"
            />
            <Table<Performance>
              rowKey="routeId"
              size="small"
              pagination={{ pageSize: 10, hideOnSinglePage: true, showSizeChanger: false }}
              dataSource={routes}
              scroll={{ x: 530 }}
              locale={{ emptyText: <Empty description={routeSearch.trim() ? 'Không tìm thấy tuyến phù hợp' : 'Chưa có dữ liệu tuyến trong khoảng này'} /> }}
              columns={[
                { title: 'Tuyến', dataIndex: 'route', sorter: (a, b) => a.route.localeCompare(b.route, 'vi') },
                { title: 'Chuyến', dataIndex: 'trips', width: 90, sorter: (a, b) => a.trips - b.trips, defaultSortOrder: 'descend' },
                { title: 'Ghế bán / tổng', width: 145, sorter: (a, b) => a.bookedSeats - b.bookedSeats,
                  render: (_, item) => `${item.bookedSeats}/${item.totalSeats}` },
                { title: 'Lấp đầy', dataIndex: 'occupancyRate', width: 160,
                  sorter: (a, b) => a.occupancyRate - b.occupancyRate,
                  render: value => <Progress percent={Number(value)} size="small" /> },
              ]}
            />
          </Card>
        </Col>
        <Col xs={24} xl={9}><Card className="dashboard-card" title={<Space><AlertOutlined />Cảnh báo vận hành</Space>} extra={<Tag color={alerts.data?.total ? 'orange' : 'green'}>{alerts.data?.total ?? 0}</Tag>}>
          <List dataSource={alerts.data?.content} locale={{ emptyText: <Empty description="Không có cảnh báo cần xử lý" /> }} renderItem={item => <List.Item><List.Item.Meta avatar={<Badge status={item.severity === 'CRITICAL' ? 'error' : item.severity === 'WARNING' ? 'warning' : 'processing'} />} title={item.title} description={item.detail} /></List.Item>} />
        </Card></Col>
      </Row>
    </>}
  </>;
}
