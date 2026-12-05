import { ArrowRightOutlined, EditOutlined, EnvironmentOutlined, PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, Drawer, Form, Input, InputNumber, message, Select, Table, Tabs, Tag, Typography } from 'antd';
import { useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';

type Stop = { stopId: number; code: string; name: string; address: string; status: string; latitude?: number; longitude?: number };
type RouteStop = { stopId: number; stopName: string; dwellMinutes?: number; minutesFromOrigin?: number; pickupAllowed?: boolean; dropoffAllowed?: boolean };
type Route = {
  routeId: number; code: string; startPoint: string; endPoint: string; distanceKm: number;
  basePrice: number; estimatedTime: string; status: string; versionNumber: number; stops: RouteStop[];
  effectiveFrom?: string; effectiveTo?: string;
};
type StopForm = Omit<Stop, 'stopId'>;
type RouteForm = Omit<Route, 'routeId' | 'stops' | 'effectiveFrom' | 'effectiveTo'> & { stopIds?: number[] };

const states: Record<string, { label: string; color: string }> = {
  ACTIVE: { label: 'Hoạt động', color: 'green' },
  DRAFT: { label: 'Bản nháp', color: 'default' },
  INACTIVE: { label: 'Ngừng hoạt động', color: 'orange' },
  ARCHIVED: { label: 'Đã lưu trữ', color: 'default' },
};
const statusOptions = (codes: string[]) => codes.map(value => ({ value, label: states[value].label }));
const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

function RouteStatus({ value }: { value: string }) {
  return <Tag className="ops-status" color={states[value]?.color}>{states[value]?.label ?? value}</Tag>;
}

export function RoutesPage() {
  const qc = useQueryClient();
  const [tab, setTab] = useState('routes');
  const [stopOpen, setStopOpen] = useState(false);
  const [routeOpen, setRouteOpen] = useState(false);
  const [editStop, setEditStop] = useState<Stop | null>(null);
  const [editRoute, setEditRoute] = useState<Route | null>(null);
  const [sf] = Form.useForm<StopForm>();
  const [rf] = Form.useForm<RouteForm>();

  const stops = useQuery({
    queryKey: ['admin-stops'],
    queryFn: async () => (await api.get<PageResponse<Stop>>('/api/admin/v1/routes/stops', { params: { page: 0, size: 200 } })).data,
  });
  const routes = useQuery({
    queryKey: ['admin-routes'],
    queryFn: async () => (await api.get<PageResponse<Route>>('/api/admin/v1/routes', { params: { page: 0, size: 200 } })).data,
  });

  const saveStop = useMutation({
    mutationFn: (values: StopForm) => editStop ? api.put(`/api/admin/v1/routes/stops/${editStop.stopId}`, values) : api.post('/api/admin/v1/routes/stops', values),
    onSuccess: () => {
      message.success('Đã lưu điểm dừng');
      setStopOpen(false);
      void qc.invalidateQueries({ queryKey: ['admin-stops'] });
      void qc.invalidateQueries({ queryKey: ['admin-routes'] });
    },
    onError: () => message.error('Không thể lưu điểm dừng'),
  });
  const saveRoute = useMutation({
    mutationFn: ({ stopIds = [], ...values }: RouteForm) => {
      const persistedStops = editRoute?.stops ?? [];
      const sameOrder = stopIds.length === persistedStops.length
        && stopIds.every((id, index) => id === persistedStops[index].stopId);
      const payload = {
        ...values,
        effectiveFrom: editRoute?.effectiveFrom,
        effectiveTo: editRoute?.effectiveTo,
        stops: stopIds.map((stopId, index) => {
          const previous = persistedStops.find(stop => stop.stopId === stopId);
          return {
            stopId,
            sequenceNumber: index + 1,
            dwellMinutes: previous?.dwellMinutes ?? 5,
            minutesFromOrigin: sameOrder ? previous?.minutesFromOrigin ?? index * 60 : index * 60,
            pickupAllowed: previous?.pickupAllowed ?? true,
            dropoffAllowed: previous?.dropoffAllowed ?? true,
          };
        }),
      };
      return editRoute ? api.put(`/api/admin/v1/routes/${editRoute.routeId}`, payload) : api.post('/api/admin/v1/routes', payload);
    },
    onSuccess: () => {
      message.success('Đã lưu tuyến');
      setRouteOpen(false);
      void qc.invalidateQueries({ queryKey: ['admin-routes'] });
      void qc.invalidateQueries({ queryKey: ['route-options'] });
    },
    onError: () => message.error('Không thể lưu tuyến'),
  });

  function openStop(stop?: Stop) {
    setEditStop(stop ?? null);
    sf.resetFields();
    sf.setFieldsValue(stop ?? { status: 'ACTIVE' });
    setStopOpen(true);
  }

  function openRoute(route?: Route) {
    setEditRoute(route ?? null);
    rf.resetFields();
    rf.setFieldsValue(route ? { ...route, stopIds: route.stops?.map(stop => stop.stopId) ?? [] } : { status: 'DRAFT', versionNumber: 1 });
    setRouteOpen(true);
  }

  return <>
    <div className="page-heading">
      <div><Typography.Title level={2}>Tuyến & điểm dừng</Typography.Title><Typography.Text type="secondary">Quản lý hành trình, giá cơ sở và các điểm đón trả khách</Typography.Text></div>
      <Button type="primary" icon={<PlusOutlined />} onClick={() => tab === 'routes' ? openRoute() : openStop()}>{tab === 'routes' ? 'Thêm tuyến' : 'Thêm điểm dừng'}</Button>
    </div>
    <Tabs activeKey={tab} onChange={setTab} items={[
      { key: 'routes', label: 'Tuyến đường', children: routes.isError ?
        <Alert type="error" showIcon message="Không thể tải tuyến đường" action={<Button size="small" onClick={() => void routes.refetch()}>Thử lại</Button>} /> :
        <Table<Route> className="ops-table" size="middle" rowKey="routeId" loading={routes.isLoading} dataSource={routes.data?.content}
          scroll={{ x: 590 }} pagination={{ hideOnSinglePage: true }} locale={{ emptyText: 'Chưa có tuyến đường' }}
          columns={[
            { title: 'Hành trình', width: '31%', render: (_, route) => <div className="ops-cell">
              <strong className="route-journey">{route.startPoint} <ArrowRightOutlined aria-label="đến" /> {route.endPoint}</strong>
              <span className="ops-detail">{route.code || 'Chưa có mã tuyến'} · Phiên bản {route.versionNumber}</span>
            </div> },
            { title: 'Cự ly / giá', width: '19%', render: (_, route) => <div className="ops-cell">
              <strong className="ops-money">{currency.format(Number(route.basePrice))}</strong>
              <span className="ops-detail">{Number(route.distanceKm).toLocaleString('vi-VN')} km{route.estimatedTime && ` · ${route.estimatedTime}`}</span>
            </div> },
            { title: 'Điểm dừng', width: '25%', render: (_, route) => route.stops?.length ?
              <details className="route-stops"><summary>{route.stops.length} điểm dừng</summary>
                <ol>{route.stops.map(stop => <li key={stop.stopId}>{stop.stopName}</li>)}</ol>
              </details> : <span className="ops-detail">Chưa có điểm dừng</span> },
            { title: 'Trạng thái', dataIndex: 'status', width: '15%', render: value => <RouteStatus value={value} /> },
            { title: 'Thao tác', width: 90, render: (_, route) => <Button size="small" icon={<EditOutlined />} onClick={() => openRoute(route)}>Sửa</Button> },
          ]} /> },
      { key: 'stops', label: 'Điểm dừng', children: stops.isError ?
        <Alert type="error" showIcon message="Không thể tải điểm dừng" action={<Button size="small" onClick={() => void stops.refetch()}>Thử lại</Button>} /> :
        <Table<Stop> className="ops-table" size="middle" rowKey="stopId" loading={stops.isLoading} dataSource={stops.data?.content}
          scroll={{ x: 480 }} pagination={{ hideOnSinglePage: true }} locale={{ emptyText: 'Chưa có điểm dừng' }}
          columns={[
            { title: 'Điểm dừng', render: (_, stop) => <div className="ops-cell"><strong><EnvironmentOutlined /> {stop.name}</strong><span className="ops-detail">{stop.code}</span></div> },
            { title: 'Địa chỉ', dataIndex: 'address' },
            { title: 'Trạng thái', dataIndex: 'status', render: value => <RouteStatus value={value} /> },
            { title: 'Thao tác', width: 90, render: (_, stop) => <Button size="small" icon={<EditOutlined />} onClick={() => openStop(stop)}>Sửa</Button> },
          ]} /> },
    ]} />
    <Drawer forceRender width="min(480px, 100vw)" title={editStop ? 'Sửa điểm dừng' : 'Thêm điểm dừng'} open={stopOpen} onClose={() => setStopOpen(false)}
      extra={<Button type="primary" loading={saveStop.isPending} onClick={() => sf.submit()}>Lưu</Button>}>
      <Form form={sf} layout="vertical" onFinish={values => saveStop.mutate(values)}>
        <Form.Item name="code" label="Mã điểm dừng" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="name" label="Tên điểm dừng" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="address" label="Địa chỉ" rules={[{ required: true }]}><Input /></Form.Item>
        <div className="ops-form-grid">
          <Form.Item name="latitude" label="Vĩ độ"><InputNumber /></Form.Item>
          <Form.Item name="longitude" label="Kinh độ"><InputNumber /></Form.Item>
        </div>
        <Form.Item name="status" label="Trạng thái" rules={[{ required: true }]}><Select options={statusOptions(['ACTIVE', 'INACTIVE', 'ARCHIVED'])} /></Form.Item>
      </Form>
    </Drawer>
    <Drawer forceRender width="min(580px, 100vw)" title={editRoute ? 'Sửa tuyến đường' : 'Thêm tuyến đường'} open={routeOpen} onClose={() => setRouteOpen(false)}
      extra={<Button type="primary" loading={saveRoute.isPending} onClick={() => rf.submit()}>Lưu</Button>}>
      <Form form={rf} layout="vertical" onFinish={values => saveRoute.mutate(values)}>
        <Form.Item name="code" label="Mã tuyến" rules={[{ required: true }]}><Input /></Form.Item>
        <div className="ops-form-grid">
          <Form.Item name="startPoint" label="Điểm đầu" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="endPoint" label="Điểm cuối" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="distanceKm" label="Khoảng cách (km)" rules={[{ required: true }]}><InputNumber min={0} /></Form.Item>
          <Form.Item name="basePrice" label="Giá cơ sở (₫)" rules={[{ required: true }]}><InputNumber min={0} /></Form.Item>
        </div>
        <Form.Item name="estimatedTime" label="Thời lượng" rules={[{ required: true }]}><Input placeholder="4 giờ 30 phút" /></Form.Item>
        <Form.Item name="stopIds" label="Điểm dừng theo thứ tự">
          <Select mode="multiple" showSearch optionFilterProp="label" loading={stops.isLoading}
            options={stops.data?.content.map(stop => ({ value: stop.stopId, label: `${stop.code} · ${stop.name}` }))} />
        </Form.Item>
        <div className="ops-form-grid">
          <Form.Item name="status" label="Trạng thái" rules={[{ required: true }]}><Select options={statusOptions(['DRAFT', 'ACTIVE', 'INACTIVE', 'ARCHIVED'])} /></Form.Item>
          <Form.Item name="versionNumber" label="Phiên bản" rules={[{ required: true }]}><InputNumber min={1} /></Form.Item>
        </div>
      </Form>
    </Drawer>
  </>;
}
