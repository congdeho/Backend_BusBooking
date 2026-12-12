import { PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, Checkbox, Drawer, Form, Input, message, Modal, Select, Table, Tag, Typography } from 'antd';
import { isAxiosError } from 'axios';
import dayjs from 'dayjs';
import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, type PageResponse } from '../../shared/api/client';
import { useAuth } from '../../shared/auth/AuthContext';
import { hasPermission } from '../../shared/auth/permissions';

type Booking = {
  bookingId: number; bookingCode: string; customerName: string; phone?: string; tripId: number;
  route: string; departureTime: string; seats: string[]; status: string; salesChannel: string;
  finalAmount: number; cancellationReason?: string;
};
type Trip = { tripId: number; routeName: string; licensePlate: string; departureTime: string };
type Seat = { seatId: number; seatNumber: string; status: string; priceSnapshot: number };
type Customer = { customerId: number; fullName: string; email: string; phone?: string };
type CounterForm = { customerId: number; tripId: number; seatIds: number[]; paidCash: boolean };

const bookingStatuses: Record<string, { label: string; color: string }> = {
  PENDING: { label: 'Chờ thanh toán', color: 'orange' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'green' },
  COMPLETED: { label: 'Hoàn tất', color: 'blue' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
  EXPIRED: { label: 'Đã hết hạn', color: 'default' },
};
const money = (amount: number) => `${Number(amount).toLocaleString('vi-VN')} ₫`;
const failure = (error: Error, fallback: string) => isAxiosError(error) ? error.response?.data?.detail || fallback : fallback;

export function BookingsPage() {
  const { user } = useAuth();
  const canSell = hasPermission(user, 'booking.counter.create') && hasPermission(user, 'trip.read')
    && hasPermission(user, 'trip.inventory.read') && hasPermission(user, 'customer.read');
  const canCancel = hasPermission(user, 'booking.manage');
  const [params, setParams] = useSearchParams();
  const tripFilter = Number(params.get('tripId')) || undefined;
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [open, setOpen] = useState(false);
  const [cancelling, setCancelling] = useState<Booking>();
  const [reason, setReason] = useState('');
  const [cancelError, setCancelError] = useState('');
  const [form] = Form.useForm<CounterForm>();
  const counterTripId = Form.useWatch('tripId', form);
  const cache = useQueryClient();

  const bookings = useQuery({
    queryKey: ['admin-bookings', page, search, tripFilter],
    queryFn: async () => (await api.get<PageResponse<Booking>>('/api/admin/v1/bookings', {
      params: { page, size: 20, q: search || undefined, tripId: tripFilter },
    })).data,
  });
  const trips = useQuery({
    queryKey: ['sale-trips'], enabled: open && canSell,
    queryFn: async () => (await api.get<PageResponse<Trip>>('/api/admin/v1/trips', {
      params: { page: 0, size: 200, status: 'OPEN_FOR_SALE', sort: 'departureTime,asc' },
    })).data.content,
  });
  const customers = useQuery({
    queryKey: ['customer-options'], enabled: open && canSell,
    queryFn: async () => (await api.get<PageResponse<Customer>>('/api/admin/v1/customers', {
      params: { page: 0, size: 200, status: 'ACTIVE' },
    })).data.content,
  });
  const seats = useQuery({
    queryKey: ['counter-seats', counterTripId], enabled: open && canSell && !!counterTripId,
    queryFn: async () => (await api.get<Seat[]>(`/api/admin/v1/trips/${counterTripId}/seat-inventory`))
      .data.filter(seat => seat.status === 'AVAILABLE'),
  });

  const refresh = () => Promise.all([
    cache.invalidateQueries({ queryKey: ['admin-bookings'] }),
    cache.invalidateQueries({ queryKey: ['counter-seats'] }),
    cache.invalidateQueries({ queryKey: ['admin-tickets'] }),
    cache.invalidateQueries({ queryKey: ['admin-trips'] }),
    cache.invalidateQueries({ queryKey: ['trip-inventory'] }),
    cache.invalidateQueries({ queryKey: ['trip-cancellation-impact'] }),
  ]);
  const create = useMutation({
    mutationFn: (values: CounterForm) => api.post('/api/admin/v1/bookings/counter', values),
    onSuccess: async () => { message.success('Đã tạo đơn tại quầy'); setOpen(false); form.resetFields(); await refresh(); },
    onError: error => message.error(failure(error, 'Không thể tạo đơn tại quầy')),
  });
  const cancel = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => api.post(`/api/admin/v1/bookings/${id}/cancel`, { reason }),
    onSuccess: async () => { message.success('Đã hủy đơn và trả ghế'); setCancelling(undefined); await refresh(); },
    onError: error => setCancelError(failure(error, 'Không thể hủy đơn đặt vé')),
  });

  return <>
    <div className="page-heading">
      <Typography.Title level={2}>Đặt vé & bán vé tại quầy</Typography.Title>
      {canSell && <Button type="primary" icon={<PlusOutlined />} onClick={() => setOpen(true)}>Tạo đơn tại quầy</Button>}
    </div>
    <div className="ops-toolbar">
      <Input.Search className="ops-search" aria-label="Tìm đơn đặt vé" allowClear placeholder="Mã đặt vé, khách hàng, điện thoại"
        onSearch={value => { setSearch(value.trim()); setPage(0); }} />
      {tripFilter && <Button onClick={() => { setPage(0); setParams({}); }}>Bỏ lọc chuyến #{tripFilter}</Button>}
    </div>
    {bookings.isError && <Alert type="error" showIcon message="Không thể tải đơn đặt vé" />}
    <Table<Booking> className="ops-table" rowKey="bookingId" loading={bookings.isLoading} dataSource={bookings.data?.content}
      pagination={{ current: page + 1, pageSize: 20, total: bookings.data?.totalElements, onChange: next => setPage(next - 1) }}
      columns={[
        { title: 'Mã đặt vé', dataIndex: 'bookingCode' },
        { title: 'Khách hàng', render: (_, row) => <div className="ops-cell">{row.customerName}<span className="ops-detail">{row.phone}</span></div> },
        { title: 'Chuyến', render: (_, row) => <div className="ops-cell">{row.route}<span className="ops-detail">{dayjs(row.departureTime).format('DD/MM/YYYY HH:mm')}</span></div> },
        { title: 'Ghế', dataIndex: 'seats', render: (values?: string[]) => values?.join(', ') },
        { title: 'Kênh', dataIndex: 'salesChannel', render: (value: string) => ({ WEB: 'Web', COUNTER: 'Tại quầy', PHONE: 'Điện thoại', MOBILE: 'Di động', PARTNER: 'Đối tác' }[value] ?? value) },
        { title: 'Tổng tiền', dataIndex: 'finalAmount', render: value => <span className="ops-money">{money(value)}</span> },
        { title: 'Trạng thái', render: (_, row) => <div className="ops-cell">
          <Tag className="ops-status" color={bookingStatuses[row.status]?.color}>{bookingStatuses[row.status]?.label ?? row.status}</Tag>
          {row.cancellationReason && <span className="ops-detail">{row.cancellationReason}</span>}
        </div> },
        ...(canCancel ? [{ title: 'Thao tác', render: (_: unknown, row: Booking) =>
          ['PENDING', 'CONFIRMED'].includes(row.status) ? <Button danger size="small" onClick={() => {
            setReason(''); setCancelError(''); setCancelling(row);
          }}>Hủy đơn</Button> : '—' }] : []),
      ]} />
    <Modal title={`Hủy đơn ${cancelling?.bookingCode ?? ''}`} open={!!cancelling} okText="Hủy đơn" cancelText="Quay lại"
      okButtonProps={{ danger: true, disabled: !reason.trim() }} confirmLoading={cancel.isPending}
      onCancel={() => setCancelling(undefined)} onOk={() => {
        if (cancelling && reason.trim()) { setCancelError(''); cancel.mutate({ id: cancelling.bookingId, reason: reason.trim() }); }
      }}>
      <p>Đơn đủ điều kiện sẽ được hủy vé và trả ghế. Với đơn đã thu tiền, hãy ghi nhận hoàn đủ tiền trước.</p>
      {cancelError && <Alert type="warning" showIcon message={cancelError} style={{ marginBottom: 12 }} />}
      <Input.TextArea aria-label="Lý do hủy đơn" maxLength={255} showCount value={reason} onChange={event => setReason(event.target.value)} />
    </Modal>
    <Drawer width="min(600px, 100vw)" title="Bán vé tại quầy" open={open} onClose={() => setOpen(false)}
      extra={<Button type="primary" loading={create.isPending} onClick={() => form.submit()}>Tạo đơn đặt vé</Button>}>
      <Form form={form} layout="vertical" initialValues={{ paidCash: true }} onFinish={values => create.mutate(values)}>
        <Form.Item name="customerId" label="Khách hàng" rules={[{ required: true }]}>
          <Select showSearch optionFilterProp="label" options={customers.data?.map(customer => ({
            value: customer.customerId, label: [customer.fullName, customer.phone || customer.email].filter(Boolean).join(' — '),
          }))} />
        </Form.Item>
        <Form.Item name="tripId" label="Chuyến" rules={[{ required: true }]}>
          <Select showSearch optionFilterProp="label" onChange={() => form.setFieldValue('seatIds', [])}
            options={trips.data?.map(trip => ({
              value: trip.tripId,
              label: `${trip.routeName} — ${trip.licensePlate} — ${dayjs(trip.departureTime).format('DD/MM HH:mm')}`,
            }))} />
        </Form.Item>
        <Form.Item name="seatIds" label="Ghế" rules={[{ required: true }]}>
          <Select mode="multiple" loading={seats.isLoading} options={seats.data?.map(seat => ({
            value: seat.seatId, label: `${seat.seatNumber} — ${money(seat.priceSnapshot)}`,
          }))} />
        </Form.Item>
        <Form.Item name="paidCash" valuePropName="checked"><Checkbox>Đã thu tiền mặt</Checkbox></Form.Item>
      </Form>
    </Drawer>
  </>;
}
