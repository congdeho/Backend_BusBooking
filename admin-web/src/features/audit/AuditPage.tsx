import { EyeOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import { Alert, Button, DatePicker, Descriptions, Drawer, Input, InputNumber, Space, Table, Tag, Typography } from 'antd';
import type { Dayjs } from 'dayjs';
import dayjs from 'dayjs';
import { useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';
import {
  driverStatuses, fleetStatuses, leaveStatuses, maintenanceStatuses, operationStatuses, refundStatuses,
  shiftStatuses, statusLabel, supportStatuses, tripStatuses, type StatusMap,
} from '../../shared/ui/status';

type AuditLog = { auditLogId: number; actorUserId?: number; action: string; resourceType: string; resourceId?: string; traceId?: string; details?: string; occurredAt: string };
const { RangePicker } = DatePicker;

const auditedStatuses: Record<string, StatusMap> = {
  'driver.update': driverStatuses,
  'driver.shift.status': shiftStatuses,
  'driver.leave.status': leaveStatuses,
  'fleet.status.change': fleetStatuses,
  'maintenance.status.change': maintenanceStatuses,
  'route.stop.update': operationStatuses,
  'support.case.status': supportStatuses,
  'finance.refund.status': refundStatuses,
  'trip.status': tripStatuses,
};

function displayDetails({ action, details }: AuditLog) {
  if (!details) return 'Không có dữ liệu chi tiết.';
  const statuses = auditedStatuses[action];
  if (!statuses) return details;
  // Only localize the leading status fields written by these actions. Leave the rest of the audit record intact.
  return details.replace(/^(?:from=([A-Z_]+);)?status=([A-Z_]+)(?=;|$)/, (_, from: string | undefined, to: string) =>
    from ? `Trạng thái ${statusLabel(statuses, from)} → ${statusLabel(statuses, to)}` : `Trạng thái ${statusLabel(statuses, to)}`);
}

export function AuditPage() {
  const [page, setPage] = useState(0), [action, setAction] = useState(''), [resourceType, setResourceType] = useState('');
  const [actorUserId, setActorUserId] = useState<number>(), [range, setRange] = useState<[Dayjs | null, Dayjs | null] | null>(null), [selected, setSelected] = useState<AuditLog>();
  const logs = useQuery({
    queryKey: ['audit-logs', page, action, resourceType, actorUserId, range?.[0]?.valueOf(), range?.[1]?.valueOf()],
    queryFn: async () => (await api.get<PageResponse<AuditLog>>('/api/admin/v1/audit-logs', { params: { page, size: 30, action: action || undefined, resourceType: resourceType || undefined, actorUserId, from: range?.[0]?.startOf('day').toISOString(), to: range?.[1]?.endOf('day').toISOString() } })).data,
  });
  const reset = () => { setAction(''); setResourceType(''); setActorUserId(undefined); setRange(null); setPage(0); };
  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Nhật ký hệ thống</Typography.Title><Typography.Text type="secondary">Theo dõi thay đổi quan trọng, người thực hiện và trace ID phục vụ điều tra sự cố</Typography.Text></div></div>
    <Space className="toolbar audit-toolbar" wrap>
      <Input allowClear prefix={<SearchOutlined />} placeholder="Hành động chính xác" value={action} onChange={(event) => { setAction(event.target.value); setPage(0); }} style={{ width: 230 }} />
      <Input allowClear placeholder="Loại tài nguyên" value={resourceType} onChange={(event) => { setResourceType(event.target.value); setPage(0); }} style={{ width: 190 }} />
      <InputNumber min={1} placeholder="ID người thao tác" value={actorUserId} onChange={(value) => { setActorUserId(value ?? undefined); setPage(0); }} style={{ width: 170 }} />
      <RangePicker value={range} format="DD/MM/YYYY" placeholder={['Từ ngày', 'Đến ngày']} onChange={(value) => { setRange(value as [Dayjs | null, Dayjs | null] | null); setPage(0); }} />
      <Button icon={<ReloadOutlined />} onClick={reset}>Đặt lại</Button>
    </Space>
    {logs.isError && <Alert showIcon type="error" message="Không tải được nhật ký hệ thống" description="Kiểm tra quyền audit.read hoặc kết nối backend." />}
    <Table rowKey="auditLogId" loading={logs.isLoading} dataSource={logs.data?.content} onRow={(record) => ({ onDoubleClick: () => setSelected(record) })} pagination={{ current: page + 1, pageSize: 30, total: logs.data?.totalElements, showTotal: (total) => `${total} sự kiện`, onChange: (next) => setPage(next - 1) }} columns={[
      { title: 'Thời gian', dataIndex: 'occurredAt', width: 180, render: (value: string) => dayjs(value).format('DD/MM/YYYY HH:mm:ss') },
      { title: 'Người thao tác', dataIndex: 'actorUserId', width: 140, render: (value?: number) => value ? `User #${value}` : <Typography.Text type="secondary">Hệ thống</Typography.Text> },
      { title: 'Hành động', dataIndex: 'action', render: (value: string) => <Tag color="blue">{value}</Tag> },
      { title: 'Tài nguyên', render: (_, record) => <><Typography.Text>{record.resourceType}</Typography.Text>{record.resourceId && <Typography.Text type="secondary"> #{record.resourceId}</Typography.Text>}</> },
      { title: 'Trace ID', dataIndex: 'traceId', ellipsis: true, render: (value?: string) => value ? <Typography.Text code copyable>{value}</Typography.Text> : '—' },
      { title: 'Thao tác', width: 120, render: (_, record) => <Button icon={<EyeOutlined />} onClick={() => setSelected(record)}>Chi tiết</Button> },
    ]} />
    <Drawer width={620} open={!!selected} onClose={() => setSelected(undefined)} title="Chi tiết sự kiện audit">{selected && <>
      <Descriptions bordered size="small" column={1} items={[
        { key: 'id', label: 'Audit ID', children: `#${selected.auditLogId}` }, { key: 'time', label: 'Thời gian', children: dayjs(selected.occurredAt).format('DD/MM/YYYY HH:mm:ss') },
        { key: 'actor', label: 'Người thao tác', children: selected.actorUserId ? `User #${selected.actorUserId}` : 'Hệ thống' }, { key: 'action', label: 'Hành động', children: <Tag color="blue">{selected.action}</Tag> },
        { key: 'resource', label: 'Tài nguyên', children: `${selected.resourceType}${selected.resourceId ? ` #${selected.resourceId}` : ''}` }, { key: 'trace', label: 'Trace ID', children: selected.traceId ? <Typography.Text code copyable>{selected.traceId}</Typography.Text> : '—' },
      ]} />
      <Typography.Title level={5} style={{ marginTop: 24 }}>Dữ liệu chi tiết</Typography.Title><pre className="audit-details">{displayDetails(selected)}</pre>
    </>}</Drawer>
  </>;
}
