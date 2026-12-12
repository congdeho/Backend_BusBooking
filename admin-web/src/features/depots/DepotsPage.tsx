import { EditOutlined, PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Button, Drawer, Form, Input, InputNumber, message, Select, Space, Table, Typography } from 'antd';
import { useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';
import { operationStatuses, statusLabel, statusOptions, StatusTag } from '../../shared/ui/status';

type Depot = { depotId: number; code: string; name: string; type: string; address: string; phone?: string; capacity?: number; status: string; occupiedSlots: number };
type DepotForm = Omit<Depot, 'depotId' | 'occupiedSlots'>;
const depotTypes = {
  BRANCH: { label: 'Chi nhánh' },
  PARKING_YARD: { label: 'Bãi đỗ xe' },
  TERMINAL: { label: 'Bến xe' },
};

export function DepotsPage() {
  const [page, setPage] = useState(0);
  const [q, setQ] = useState('');
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Depot | null>(null);
  const [form] = Form.useForm<DepotForm>();
  const client = useQueryClient();
  const depots = useQuery({ queryKey: ['depots', page, q], queryFn: async () => (await api.get<PageResponse<Depot>>('/api/admin/v1/depots', { params: { page, size: 20, q: q || undefined } })).data });
  const save = useMutation({
    mutationFn: async (values: DepotForm) => editing ? api.put(`/api/admin/v1/depots/${editing.depotId}`, values) : api.post('/api/admin/v1/depots', values),
    onSuccess: async () => { message.success('Đã lưu bãi xe'); setOpen(false); setEditing(null); form.resetFields(); await client.invalidateQueries({ queryKey: ['depots'] }); },
    onError: () => message.error('Không thể lưu bãi xe'),
  });
  function edit(record?: Depot) {
    setEditing(record ?? null);
    form.setFieldsValue(record ?? { type: 'PARKING_YARD', status: 'ACTIVE' } as DepotForm);
    setOpen(true);
  }
  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Bãi & chi nhánh</Typography.Title><Typography.Text type="secondary">Quản lý sức chứa và điểm vận hành</Typography.Text></div><Button type="primary" icon={<PlusOutlined />} onClick={() => edit()}>Thêm bãi</Button></div>
    <Space className="toolbar"><Input.Search allowClear placeholder="Tìm mã, tên, địa chỉ" onSearch={(value) => { setQ(value); setPage(0); }} /></Space>
    <Table rowKey="depotId" loading={depots.isLoading} dataSource={depots.data?.content} pagination={{ current: page + 1, pageSize: 20, total: depots.data?.totalElements, onChange: (next) => setPage(next - 1) }} columns={[
      { title: 'Mã', dataIndex: 'code' }, { title: 'Tên bãi', dataIndex: 'name' },
      { title: 'Loại', dataIndex: 'type', render: value => statusLabel(depotTypes, value) }, { title: 'Địa chỉ', dataIndex: 'address' },
      { title: 'Sức chứa', dataIndex: 'capacity' }, { title: 'Đang đỗ', dataIndex: 'occupiedSlots' },
      { title: 'Trạng thái', dataIndex: 'status', render: value => <StatusTag statuses={operationStatuses} value={value} /> },
      { title: 'Thao tác', width: 120, render: (_, record) => <Button type="link" icon={<EditOutlined />} onClick={() => edit(record)}>Sửa</Button> },
    ]} />
    <Drawer title={editing ? 'Chỉnh sửa bãi' : 'Thêm bãi'} width={520} open={open} onClose={() => setOpen(false)} extra={<Button type="primary" loading={save.isPending} onClick={() => form.submit()}>Lưu</Button>}>
      <Form form={form} layout="vertical" onFinish={(values) => save.mutate(values)}>
        <Form.Item name="code" label="Mã bãi" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="name" label="Tên bãi" rules={[{ required: true }]}><Input /></Form.Item>
        <Form.Item name="type" label="Loại" rules={[{ required: true }]}><Select options={statusOptions(depotTypes)} /></Form.Item>
        <Form.Item name="address" label="Địa chỉ" rules={[{ required: true }]}><Input.TextArea /></Form.Item>
        <Form.Item name="phone" label="Điện thoại"><Input /></Form.Item>
        <Form.Item name="capacity" label="Sức chứa"><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
        <Form.Item name="status" label="Trạng thái"><Select options={statusOptions(operationStatuses, ['ACTIVE', 'INACTIVE'])}
          labelRender={({ value }) => statusLabel(operationStatuses, String(value))} /></Form.Item>
      </Form>
    </Drawer>
  </>;
}
