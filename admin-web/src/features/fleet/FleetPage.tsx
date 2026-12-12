import { EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, DatePicker, Drawer, Form, Input, InputNumber, message, Select, Space, Table, Tag, Typography } from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useState } from 'react';
import axios from 'axios';
import { api, type PageResponse } from '../../shared/api/client';
import { fleetStatuses, statusLabel, statusOptions, StatusTag } from '../../shared/ui/status';
import { useAuth } from '../../shared/auth/AuthContext';
import { hasPermission } from '../../shared/auth/permissions';

type FleetBus = { busId: number; licensePlate: string; busType: string; manufacturer?: string; modelName?: string; manufactureYear?: number; totalSeats: number; depotId?: number; depotName?: string; odometerKm: number; registrationExpiry?: string; inspectionExpiry?: string; insuranceExpiry?: string; status: string; alerts: string[]; seatNumbers?: string[] };
type Depot = { depotId: number; name: string; code: string };
type FleetForm = Omit<FleetBus, 'busId' | 'depotName' | 'alerts' | 'registrationExpiry' | 'inspectionExpiry' | 'insuranceExpiry'> & { registrationExpiry?: Dayjs; inspectionExpiry?: Dayjs; insuranceExpiry?: Dayjs; driverId?: number };

export function FleetPage() {
  const { user } = useAuth();
  const canManage = hasPermission(user, 'fleet.manage');
  const [page, setPage] = useState(0); const [q, setQ] = useState(''); const [open, setOpen] = useState(false); const [editing, setEditing] = useState<FleetBus | null>(null);
  const [form] = Form.useForm<FleetForm>(); const client = useQueryClient();
  const seatCount = Form.useWatch('totalSeats', form);
  const existingSeats = editing?.seatNumbers ?? [];
  const seatLabels = existingSeats.length ? existingSeats : Number.isInteger(seatCount) && seatCount >= 1 && seatCount <= 200
    ? Array.from({ length: seatCount }, (_, index) => `A${String(index + 1).padStart(seatCount > 99 ? 3 : 2, '0')}`)
    : [];
  const buses = useQuery({ queryKey: ['fleet-buses', page, q], queryFn: async () => (await api.get<PageResponse<FleetBus>>('/api/admin/v1/fleet/buses', { params: { page, size: 20, q: q || undefined } })).data });
  const depots = useQuery({ queryKey: ['depot-options'], enabled: open && hasPermission(user, 'depot.read'), queryFn: async () => (await api.get<PageResponse<Depot>>('/api/admin/v1/depots', { params: { page: 0, size: 200, status: 'ACTIVE' } })).data.content });
  const save = useMutation({ mutationFn: async (values: FleetForm) => {
    const payload = { ...values, registrationExpiry: values.registrationExpiry?.format('YYYY-MM-DD'), inspectionExpiry: values.inspectionExpiry?.format('YYYY-MM-DD'), insuranceExpiry: values.insuranceExpiry?.format('YYYY-MM-DD') };
    return editing ? api.put(`/api/admin/v1/fleet/buses/${editing.busId}`, payload) : api.post('/api/admin/v1/fleet/buses', payload);
  }, onSuccess: async () => { message.success('Đã lưu xe'); setOpen(false); form.resetFields(); await client.invalidateQueries({ queryKey: ['fleet-buses'] }); }, onError: error => message.error(axios.isAxiosError(error) ? error.response?.data?.detail || 'Không thể lưu xe' : 'Không thể lưu xe') });
  function edit(bus?: FleetBus) {
    setEditing(bus ?? null);
    form.resetFields();
    form.setFieldsValue(bus ? { ...bus, registrationExpiry: bus.registrationExpiry ? dayjs(bus.registrationExpiry) : undefined, inspectionExpiry: bus.inspectionExpiry ? dayjs(bus.inspectionExpiry) : undefined, insuranceExpiry: bus.insuranceExpiry ? dayjs(bus.insuranceExpiry) : undefined } : { status: 'ACTIVE', odometerKm: 0 } as FleetForm);
    setOpen(true);
  }
  const loadError = buses.isError
    ? axios.isAxiosError(buses.error)
      ? buses.error.response?.status === 401
        ? 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.'
        : buses.error.response?.status === 403
          ? 'Tài khoản không có quyền xem đội xe.'
          : buses.error.response
            ? `API trả về lỗi ${buses.error.response.status}.`
            : 'Không kết nối được backend tại cổng 8080.'
      : 'Có lỗi không xác định khi tải danh sách xe.'
    : null;
  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Đội xe</Typography.Title><Typography.Text type="secondary">Hồ sơ, giấy tờ và tình trạng khai thác</Typography.Text></div>{canManage && <Button type="primary" icon={<PlusOutlined />} onClick={() => edit()}>Thêm xe</Button>}</div>
    <Space className="toolbar"><Input.Search allowClear placeholder="Biển số, loại xe, model" onSearch={(v) => { setQ(v); setPage(0); }} /></Space>
    {loadError && <Alert
      type="error"
      showIcon
      message="Không thể tải dữ liệu đội xe"
      description={loadError}
      action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void buses.refetch()}>Thử lại</Button>}
      style={{ marginBottom: 16 }}
    />}
    <Table rowKey="busId" loading={buses.isLoading} dataSource={buses.data?.content} pagination={{ current: page + 1, pageSize: 20, total: buses.data?.totalElements, onChange: n => setPage(n - 1) }} columns={[
      { title: 'Biển số', dataIndex: 'licensePlate' }, { title: 'Loại xe', dataIndex: 'busType' }, { title: 'Hãng / model', render: (_, b) => [b.manufacturer, b.modelName].filter(Boolean).join(' ') || '—' },
      { title: 'Bãi hiện tại', dataIndex: 'depotName' }, { title: 'Số ghế', render: (_, bus) => bus.seatNumbers?.length ? bus.totalSeats : <Tag color="orange">Chưa có sơ đồ</Tag> }, { title: 'Km', dataIndex: 'odometerKm' },
      { title: 'Trạng thái', dataIndex: 'status', render: value => <StatusTag statuses={fleetStatuses} value={value} /> },
      { title: 'Cảnh báo', dataIndex: 'alerts', render: alerts => alerts?.length ? <Alert type="warning" showIcon message={alerts.join(', ')} /> : '—' },
      { title: 'Thao tác', width: 120, render: (_, b) => canManage ? <Button type="link" icon={<EditOutlined />} onClick={() => edit(b)}>Sửa</Button> : null },
    ]} />
    <Drawer width={600} title={editing ? 'Chỉnh sửa xe' : 'Thêm xe'} open={open} onClose={() => setOpen(false)} extra={<Button type="primary" loading={save.isPending} onClick={() => form.submit()}>Lưu</Button>}>
      <Form form={form} layout="vertical" onFinish={v => save.mutate(v)}>
        <Form.Item name="licensePlate" label="Biển số" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="busType" label="Loại xe" rules={[{ required: true }]}><Input /></Form.Item>
        <Space.Compact block><Form.Item name="manufacturer" label="Hãng" style={{ width: '50%' }}><Input /></Form.Item><Form.Item name="modelName" label="Model" style={{ width: '50%' }}><Input /></Form.Item></Space.Compact>
        <Space.Compact block><Form.Item name="manufactureYear" label="Năm SX" style={{ width: '50%' }}><InputNumber min={1950} max={2100} style={{ width: '100%' }} /></Form.Item><Form.Item name="totalSeats" label="Số ghế" rules={[{ required: true }]} style={{ width: '50%' }}><InputNumber min={1} max={200} precision={0} disabled={existingSeats.length > 0} style={{ width: '100%' }} /></Form.Item></Space.Compact>
        {seatLabels.length > 0 && (
          <Form.Item label="Sơ đồ ghế" extra={existingSeats.length
            ? 'Các ghế hiện có được giữ nguyên khi sửa hồ sơ xe.'
            : 'Hệ thống tạo các ghế này khi lưu xe.'}>
            <div aria-label="Sơ đồ ghế" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 6, maxWidth: 320, maxHeight: 192, overflow: 'auto' }}>
              {seatLabels.map(label => <Tag key={label} style={{ margin: 0, textAlign: 'center' }}>{label}</Tag>)}
            </div>
          </Form.Item>
        )}
        <Form.Item name="depotId" label="Bãi hiện tại"><Select allowClear options={depots.data?.map(d => ({ value: d.depotId, label: `${d.code} — ${d.name}` }))} /></Form.Item>
        <Form.Item name="odometerKm" label="Số km"><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
        <Space.Compact block><Form.Item name="registrationExpiry" label="Hạn đăng ký"><DatePicker /></Form.Item><Form.Item name="inspectionExpiry" label="Hạn đăng kiểm"><DatePicker /></Form.Item><Form.Item name="insuranceExpiry" label="Hạn bảo hiểm"><DatePicker /></Form.Item></Space.Compact>
        <Form.Item name="status" label="Trạng thái" rules={[{ required: true }]}><Select options={statusOptions(fleetStatuses)}
          labelRender={({ value }) => statusLabel(fleetStatuses, String(value))} /></Form.Item>
      </Form>
    </Drawer>
  </>;
}
