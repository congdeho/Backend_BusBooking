import { QrcodeOutlined, ReloadOutlined, ScanOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, Drawer, Empty, Form, Input, message, Modal, Pagination, Select, Spin, Table, Tabs, Tag, Typography } from 'antd';
import dayjs from 'dayjs';
import { useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';
import { useAuth } from '../../shared/auth/AuthContext';

type TicketTrip = {
  tripId: number;
  routeName: string;
  licensePlate: string;
  departureTime: string;
  boardingGate?: string;
};

type ScheduleOption = {
  scheduleId: number;
  startPoint: string;
  endPoint: string;
  licensePlate: string;
  departureTime: string;
};

type Ticket = {
  ticketId: number;
  ticketCode: string;
  bookingCode: string;
  passengerName: string;
  phone?: string;
  seatNumber: string;
  price: number | null;
  status: string;
  issuedAt: string;
  trip: TicketTrip;
  canRotateQr: boolean;
};

type Qr = { payload: string; imageBase64: string };

type ScanResult = {
  ticketCode: string;
  status: string;
  passengerName: string;
  seatNumber: string;
  tripId: number;
  trip: TicketTrip;
  replayed: boolean;
  alreadyBoarded: boolean;
  scannedAt?: string | null;
};

type ScanForm = {
  tripId: number;
  qrPayload: string;
  deviceId?: string;
};

const ticketStatuses: Record<string, { label: string; color: string }> = {
  BOOKED: { label: 'Đã đặt', color: 'blue' },
  ISSUED: { label: 'Đã phát hành', color: 'blue' },
  CHECKED_IN: { label: 'Đã xác nhận có mặt', color: 'cyan' },
  BOARDED: { label: 'Đã lên xe', color: 'geekblue' },
  USED: { label: 'Đã hoàn tất chuyến', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
  REFUNDED: { label: 'Đã hoàn tiền', color: 'red' },
  NO_SHOW: { label: 'Vắng mặt', color: 'orange' },
};

const PAGE_SIZE = 20;

function TicketStatusTag({ status }: { status: string }) {
  const { label, color } = ticketStatuses[status] ?? { label: 'Chưa cập nhật', color: 'default' };
  return <Tag className="ops-status" color={color}>{label}</Tag>;
}

function tripTime(trip: TicketTrip) {
  return trip.departureTime ? dayjs(trip.departureTime).format('DD/MM/YYYY HH:mm') : 'Chưa có giờ chạy';
}

function tripOption(trip: TicketTrip) {
  return {
    value: trip.tripId,
    label: `#${trip.tripId} · ${trip.routeName} · ${trip.licensePlate || 'Chưa có xe'} · ${tripTime(trip)}`,
  };
}

function ticketPrice(price: Ticket['price']) {
  return price == null ? '—' : price.toLocaleString('vi-VN') + ' ₫';
}

function TripDetails({ trip, showGate = true }: { trip?: TicketTrip; showGate?: boolean }) {
  if (!trip) return <Typography.Text type="secondary">Chưa có thông tin chuyến</Typography.Text>;
  return (
    <>
      <Typography.Text strong>{trip.routeName || 'Chưa có tuyến'}</Typography.Text>
      <br />
      <Typography.Text type="secondary">
        Chuyến #{trip.tripId} · Xe {trip.licensePlate || 'chưa phân công'} · {tripTime(trip)}
      </Typography.Text>
      {showGate && trip.boardingGate && <><br /><Typography.Text type="secondary">Cửa đón: {trip.boardingGate}</Typography.Text></>}
    </>
  );
}

function TicketReference({ ticket }: { ticket: Ticket }) {
  return (
    <div className="ops-cell">
      <strong>{ticket.ticketCode}</strong>
      <span className="ops-detail">Đơn {ticket.bookingCode}</span>
      {ticket.issuedAt && (
        <span className="ops-detail">Phát hành {dayjs(ticket.issuedAt).format('DD/MM/YYYY HH:mm')}</span>
      )}
    </div>
  );
}

function TicketPassenger({ ticket }: { ticket: Ticket }) {
  return (
    <div className="ops-cell">
      <strong>{ticket.passengerName}</strong>
      <span className="ops-detail">
        Ghế {ticket.seatNumber}{ticket.phone && ` · ${ticket.phone}`}
      </span>
    </div>
  );
}

export function TicketsPage() {
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const isAdmin = !!user && [user.role, ...(user.roles ?? [])].some(role => role === 'ADMIN' || role === 'SUPER_ADMIN');
  const canRead = isAdmin || !!user?.permissions?.includes('ticket.read');
  const canScan = isAdmin || !!user?.permissions?.includes('ticket.scan');
  const canIssue = isAdmin || !!user?.permissions?.includes('ticket.issue');
  const [activeTab, setActiveTab] = useState(canRead ? 'list' : 'scan');
  const [page, setPage] = useState(0);
  const [searchInput, setSearchInput] = useState('');
  const [q, setQ] = useState('');
  const [tripFilter, setTripFilter] = useState<number>();
  const [qrTicket, setQrTicket] = useState<Ticket | null>(null);
  const [scanResult, setScanResult] = useState<ScanResult | null>(null);
  const [scanError, setScanError] = useState('');
  const [scanForm] = Form.useForm<ScanForm>();
  const selectedTripId = Form.useWatch('tripId', scanForm);

  const tickets = useQuery({
    queryKey: ['admin-tickets', page, q, tripFilter],
    enabled: canRead,
    queryFn: async () => (await api.get<PageResponse<Ticket>>('/api/admin/v1/tickets', {
      params: { page, size: PAGE_SIZE, q: q || undefined, tripId: tripFilter },
    })).data,
  });

  const tripOptions = useQuery({
    queryKey: ['ticket-filter-trips'],
    enabled: canRead && activeTab === 'list',
    queryFn: async () => {
      const { data } = await api.get<ScheduleOption[]>('/api/schedules');
      return data.sort((a, b) => (b.departureTime || '').localeCompare(a.departureTime || '') || b.scheduleId - a.scheduleId)
        .map(schedule => tripOption({
          tripId: schedule.scheduleId,
          routeName: [schedule.startPoint, schedule.endPoint].filter(Boolean).join(' → '),
          licensePlate: schedule.licensePlate,
          departureTime: schedule.departureTime,
        }));
    },
  });

  const boardingTrips = useQuery({
    queryKey: ['ticket-boarding-trips'],
    enabled: canScan && activeTab === 'scan',
    queryFn: async () => (await api.get<TicketTrip[]>('/api/admin/v1/tickets/boarding-trips')).data,
  });

  const qr = useQuery({
    queryKey: ['ticket-qr', qrTicket?.ticketId],
    enabled: !!qrTicket,
    queryFn: async () => (await api.get<Qr>(`/api/admin/v1/tickets/${qrTicket!.ticketId}/qr`)).data,
  });

  const reissue = useMutation({
    mutationFn: (id: number) => api.post<Ticket>(`/api/admin/v1/tickets/${id}/reissue`),
    onSuccess: async ({ data }) => {
      setQrTicket(current => current?.ticketId === data.ticketId ? data : current);
      message.success('Đã đổi mã QR. Mã cũ không còn hiệu lực.');
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['admin-tickets'] }),
        queryClient.invalidateQueries({ queryKey: ['ticket-qr'] }),
      ]);
    },
    onError: (error: { response?: { data?: { detail?: string } } }) =>
      message.error(error.response?.data?.detail || 'Không thể đổi mã QR'),
  });

  function confirmQrRotation(ticket: Ticket) {
    Modal.confirm({
      title: 'Đổi mã QR của vé?',
      content: 'Dùng khi mã hiện tại bị lộ. Mã cũ trong email sẽ hết hiệu lực ngay. Khách mở Vé của tôi để lấy mã mới.',
      okText: 'Đổi mã QR',
      cancelText: 'Quay lại',
      onOk: () => reissue.mutateAsync(ticket.ticketId),
    });
  }

  const scan = useMutation({
    mutationFn: (values: ScanForm) => api.post<ScanResult>('/api/admin/v1/tickets/scan', { ...values, action: 'BOARD' }, {
      headers: { 'Idempotency-Key': crypto.randomUUID() },
    }),
    onMutate: () => {
      setScanResult(null);
      setScanError('');
    },
    onSuccess: ({ data }) => {
      setScanResult(data);
      if (!data.alreadyBoarded && !data.replayed) {
        message.success(`Đã xác nhận lên xe cho ghế ${data.seatNumber}`);
        void queryClient.invalidateQueries({ queryKey: ['admin-tickets'] });
      }
      scanForm.setFieldValue('qrPayload', '');
    },
    onError: (error: { response?: { data?: { detail?: string } } }) =>
      setScanError(error.response?.data?.detail || 'Không thể xác nhận lên xe. Hãy kiểm tra mã QR và trạng thái chuyến.'),
  });

  const visibleTickets = tickets.data?.content ?? [];
  const hasFilters = Boolean(tripFilter || q || searchInput);
  const totalTickets = tickets.data?.totalElements ?? 0;
  const showQr = (ticket: Ticket) => ['ISSUED', 'BOOKED', 'CHECKED_IN'].includes(ticket.status) ? (
    <Button size="small" icon={<QrcodeOutlined />} onClick={() => setQrTicket(ticket)}>Xem QR</Button>
  ) : <span className="ops-detail">—</span>;

  const listing = (
    <div className="ops-responsive">
      <div className="page-heading">
        <div>
          <Typography.Title level={2}>Vé & kiểm soát lên xe</Typography.Title>
        </div>
      </div>
      <div className="ops-toolbar ticket-filters" role="group" aria-label="Bộ lọc vé">
        <Input.Search
          className="ops-search"
          aria-label="Tìm mã vé, mã đặt vé hoặc hành khách"
          allowClear
          placeholder="Mã vé, mã đặt vé, hành khách"
          value={searchInput}
          onChange={event => {
            setSearchInput(event.target.value);
            if (!event.target.value) {
              setQ('');
              setPage(0);
            }
          }}
          onSearch={value => {
            setQ(value.trim());
            setPage(0);
          }}
        />
        <Select
          className="ticket-trip-filter"
          aria-label="Lọc vé theo chuyến xe"
          placeholder="Tất cả chuyến xe"
          showSearch
          allowClear
          optionFilterProp="label"
          loading={tripOptions.isFetching}
          value={tripFilter}
          options={tripOptions.data}
          onChange={value => {
            setTripFilter(value);
            setPage(0);
          }}
        />
        {hasFilters && <Button onClick={() => {
          setSearchInput('');
          setQ('');
          setTripFilter(undefined);
          setPage(0);
        }}>Xóa lọc</Button>}
      </div>
      {tripOptions.isError && <Alert type="error" showIcon message="Không tải được danh sách chuyến để lọc" />}
      {tickets.isError ? (
        <Alert type="error" showIcon message="Không tải được danh sách vé" />
      ) : tickets.isLoading ? (
        <div className="ops-loading"><Spin /></div>
      ) : visibleTickets.length === 0 ? (
        <Empty description={hasFilters ? 'Không tìm thấy vé phù hợp' : 'Chưa có vé'} />
      ) : (
        <>
          <Table<Ticket>
            className="ops-table ticket-desktop"
            tableLayout="fixed"
            rowKey="ticketId"
            dataSource={visibleTickets}
            pagination={false}
            columns={[
              { title: 'Vé / đơn', width: '20%', render: (_, ticket) => <TicketReference ticket={ticket} /> },
              { title: 'Hành khách', width: '17%', render: (_, ticket) => <TicketPassenger ticket={ticket} /> },
              { title: 'Chuyến / xe', width: '28%', render: (_, ticket) => <TripDetails trip={ticket.trip} showGate={false} /> },
              { title: 'Giá vé', width: '11%', dataIndex: 'price', render: ticketPrice },
              { title: 'Trạng thái', width: '12%', dataIndex: 'status', render: status => <TicketStatusTag status={status} /> },
              { title: 'Thao tác', width: '12%', render: (_, ticket) => showQr(ticket) },
            ]}
          />
          <div className="ticket-cards">
            {visibleTickets.map(ticket => (
              <article key={ticket.ticketId} className="trip-card ticket-card">
                <div className="ticket-card-header">
                  <TicketReference ticket={ticket} />
                  <TicketStatusTag status={ticket.status} />
                </div>
                <div className="ticket-card-details">
                  <div><TripDetails trip={ticket.trip} showGate={false} /></div>
                  <TicketPassenger ticket={ticket} />
                </div>
                <div className="ticket-card-footer">
                  <Typography.Text strong>{ticketPrice(ticket.price)}</Typography.Text>
                  {showQr(ticket)}
                </div>
              </article>
            ))}
          </div>
        </>
      )}
      {totalTickets > 0 && <div className="ops-pagination">
        <Typography.Text type="secondary">{totalTickets} vé</Typography.Text>
        <Pagination size="small" current={page + 1} pageSize={PAGE_SIZE} total={totalTickets}
          showSizeChanger={false} onChange={number => setPage(number - 1)} />
      </div>}
    </div>
  );

  const scanner = (
    <div style={{ maxWidth: 640 }}>
      <Typography.Title level={3}>Quét QR khi khách lên xe</Typography.Title>
      <Typography.Paragraph type="secondary">
        Chọn chuyến theo biển số xe và giờ khởi hành, rồi quét QR khi khách lên xe.
      </Typography.Paragraph>
      <Form<ScanForm>
        form={scanForm}
        layout="vertical"
        onFinish={values => scan.mutate(values)}
      >
        <Form.Item name="tripId" label="Chuyến đang kiểm vé" rules={[{ required: true, message: 'Chọn chuyến đang kiểm vé' }]}>
          <Select
            showSearch
            optionFilterProp="label"
            placeholder="Chọn chuyến theo tuyến, giờ chạy hoặc biển số"
            loading={boardingTrips.isFetching}
            disabled={scan.isPending}
            notFoundContent="Chưa có chuyến đang đón khách hoặc đang chạy"
            onChange={() => {
              scanForm.setFieldValue('qrPayload', '');
              setScanResult(null);
              setScanError('');
            }}
            options={boardingTrips.data?.map(tripOption)}
          />
        </Form.Item>
        {boardingTrips.isError && <Alert type="error" showIcon message="Không tải được danh sách chuyến" />}
        <Form.Item name="qrPayload" label="Nội dung mã QR" rules={[{ required: true, message: 'Nhập nội dung mã QR của vé' }]}>
          <Input.TextArea rows={5} disabled={!selectedTripId || scan.isPending} />
        </Form.Item>
        <Form.Item name="deviceId" label="Mã thiết bị (không bắt buộc)">
          <Input />
        </Form.Item>
        <Button type="primary" htmlType="submit" icon={<ScanOutlined />} loading={scan.isPending} disabled={!selectedTripId}>
          Xác nhận lên xe
        </Button>
      </Form>
      {scanError && <Alert style={{ marginTop: 16 }} type="error" showIcon message={scanError} />}
      {scanResult && (
        <div style={{ marginTop: 24 }} role="status">
          {scanResult.alreadyBoarded && <Alert type="warning" showIcon message="Vé đã được xác nhận lên xe"
            description={scanResult.scannedAt ? `Lần xác nhận đầu ${dayjs(scanResult.scannedAt).format('HH:mm:ss DD/MM/YYYY')}` : undefined} />}
          {scanResult.replayed && <Alert type="info" showIcon message="Lần quét này đã được ghi nhận" />}
          <Typography.Title level={4}>{scanResult.passengerName}</Typography.Title>
          <p>Vé {scanResult.ticketCode} · Ghế {scanResult.seatNumber}</p>
          <p><TripDetails trip={scanResult.trip} /></p>
          <TicketStatusTag status={scanResult.status} />
        </div>
      )}
    </div>
  );

  return (
    <>
      <Tabs activeKey={activeTab} onChange={setActiveTab} items={[
        ...(canRead ? [{ key: 'list', label: 'Danh sách vé', children: listing }] : []),
        ...(canScan ? [{ key: 'scan', label: 'Quét QR', children: scanner }] : []),
      ]} />
      <Drawer
        width="min(460px, 100vw)"
        title={`Mã QR vé ${qrTicket?.ticketCode ?? ''}`}
        open={!!qrTicket}
        onClose={() => setQrTicket(null)}
        extra={canIssue && qrTicket?.canRotateQr && (
          <Button icon={<ReloadOutlined />} loading={reissue.isPending} onClick={() => confirmQrRotation(qrTicket)}>
            Đổi mã QR
          </Button>
        )}
      >
        {qrTicket && <Typography.Paragraph><TripDetails trip={qrTicket.trip} /></Typography.Paragraph>}
        {qr.data?.imageBase64
          ? <img alt="Mã QR của vé" src={`data:image/png;base64,${qr.data.imageBase64}`} style={{ maxWidth: '100%' }} />
          : <Typography.Text>{qr.isLoading ? 'Đang tải mã QR…' : 'Chưa có mã QR'}</Typography.Text>}
        <Input.TextArea
          aria-label="Nội dung mã QR để sao chép"
          style={{ marginTop: 16 }}
          rows={5}
          readOnly
          value={qr.data?.payload}
        />
      </Drawer>
    </>
  );
}
