import { CheckOutlined, CloseOutlined, DollarOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert, Button, Empty, Form, Input, InputNumber, message, Modal,
  Pagination, Select, Spin, Table, Tabs, Tag, Typography,
} from 'antd';
import { isAxiosError } from 'axios';
import dayjs from 'dayjs';
import { useState, type ReactNode } from 'react';
import { api, type PageResponse } from '../../shared/api/client';

type Summary = {
  successfulRevenue: number;
  completedRefunds: number;
  netRevenue: number;
  successfulPayments: number;
  pendingRefunds: number;
};

type Payment = {
  id: number;
  bookingCode: string;
  customerName: string;
  method: string;
  transactionId?: string;
  amount: number;
  refundableAmount: number;
  paymentTime?: string;
  status: string;
};

type Refund = {
  id: number;
  bookingCode: string;
  amount: number;
  reason: string;
  status: string;
  requestedAt?: string;
  decisionNote?: string;
  bookingCancellation?: boolean;
  transactionId?: string;
  merchantReference?: string;
};

type RefundDecision = 'APPROVED' | 'REJECTED' | 'COMPLETED';
type RefundRequest = { amount: number; reason: string };
type StatusLabel = { label: string; color: string };

const PAGE_SIZE = 20;
const financeUrl = '/api/admin/v1/finance';
const numberFormat = new Intl.NumberFormat('vi-VN');
const money = (amount: number) => <span className="ops-money">{numberFormat.format(amount)}&nbsp;₫</span>;
const dateTime = (time?: string) => time && dayjs(time).isValid() ? dayjs(time).format('DD/MM/YYYY HH:mm') : '—';

const paymentMethods: Record<string, string> = { VNPAY: 'VNPay', CASH: 'Tiền mặt', CARD: 'Thẻ' };
const paymentStatuses: Record<string, StatusLabel> = {
  PENDING: { label: 'Chờ thanh toán', color: 'orange' },
  SUCCESS: { label: 'Thành công', color: 'green' },
  FAILED: { label: 'Thất bại', color: 'red' },
};
const refundStatuses: Record<string, StatusLabel> = {
  REQUESTED: { label: 'Chờ duyệt', color: 'orange' },
  APPROVED: { label: 'Đã duyệt', color: 'blue' },
  REJECTED: { label: 'Đã từ chối', color: 'red' },
  COMPLETED: { label: 'Đã hoàn tiền', color: 'green' },
};
const decisionTitles: Record<RefundDecision, string> = {
  APPROVED: 'Duyệt yêu cầu hoàn tiền',
  REJECTED: 'Từ chối yêu cầu hoàn tiền',
  COMPLETED: 'Ghi nhận đã hoàn tiền',
};

function statusOptions(statuses: Record<string, StatusLabel>) {
  return Object.entries(statuses).map(([value, { label }]) => ({ value, label }));
}

function statusTag(status: StatusLabel | undefined) {
  return <Tag className="ops-status" color={status?.color}>{status?.label ?? 'Chưa xác định'}</Tag>;
}

function errorDetail(error: Error, fallback: string) {
  return isAxiosError<{ detail?: string }>(error) ? error.response?.data?.detail || fallback : fallback;
}

type FinanceColumn<T> = {
  key: string;
  title: string;
  width?: number;
  render: (row: T) => ReactNode;
};

function FinanceResults<T extends { id: number }>({ result, columns, page, onPageChange, emptyText }: {
  result: { data?: PageResponse<T>; isLoading: boolean; isError: boolean };
  columns: FinanceColumn<T>[];
  page: number;
  onPageChange: (page: number) => void;
  emptyText: string;
}) {
  if (result.isLoading) return <div className="ops-loading"><Spin aria-label="Đang tải dữ liệu" /></div>;
  if (result.isError) return <Alert type="error" showIcon message="Không thể tải dữ liệu. Hãy thử làm mới." />;

  const rows = result.data?.content ?? [];
  const total = result.data?.totalElements ?? 0;

  return (
    <>
      <Table<T>
        className="ops-table finance-table"
        rowKey="id"
        tableLayout="fixed"
        dataSource={rows}
        pagination={false}
        columns={columns.map(({ render, ...column }) => ({ ...column, render: (_, row) => render(row) }))}
        locale={{ emptyText }}
      />
      <div className="finance-cards">
        {rows.length === 0 ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={emptyText} /> : rows.map(row => (
          <article className="finance-card" key={row.id}>
            <dl>
              {columns.map(column => (
                <div className={column.key === 'reason' || column.key === 'actions' ? 'finance-card-wide' : undefined} key={column.key}>
                  <dt>{column.title}</dt>
                  <dd>{column.render(row)}</dd>
                </div>
              ))}
            </dl>
          </article>
        ))}
      </div>
      {total > PAGE_SIZE && (
        <div className="ops-pagination">
          <span className="ops-detail">{numberFormat.format(total)} kết quả</span>
          <Pagination current={page + 1} total={total} pageSize={PAGE_SIZE} showSizeChanger={false}
            responsive onChange={next => onPageChange(next - 1)} />
        </div>
      )}
    </>
  );
}

export function FinancePage() {
  const queryClient = useQueryClient();
  const [paymentPage, setPaymentPage] = useState(0);
  const [refundPage, setRefundPage] = useState(0);
  const [search, setSearch] = useState('');
  const [paymentStatus, setPaymentStatus] = useState<string>();
  const [method, setMethod] = useState<string>();
  const [refundStatus, setRefundStatus] = useState<string>();
  const [refundPayment, setRefundPayment] = useState<Payment>();
  const [decision, setDecision] = useState<{ refund: Refund; status: RefundDecision }>();
  const [refundForm] = Form.useForm<RefundRequest>();
  const [decisionForm] = Form.useForm<{ note: string }>();

  const summary = useQuery({
    queryKey: ['finance-summary'],
    queryFn: async () => (await api.get<Summary>(`${financeUrl}/summary`)).data,
  });
  const payments = useQuery({
    queryKey: ['finance-payments', paymentPage, search, paymentStatus, method],
    queryFn: async () => (await api.get<PageResponse<Payment>>(`${financeUrl}/payments`, {
      params: { page: paymentPage, size: PAGE_SIZE, q: search || undefined, status: paymentStatus, method },
    })).data,
  });
  const refunds = useQuery({
    queryKey: ['finance-refunds', refundPage, refundStatus],
    queryFn: async () => (await api.get<PageResponse<Refund>>(`${financeUrl}/refunds`, {
      params: { page: refundPage, size: PAGE_SIZE, status: refundStatus },
    })).data,
  });
  const refresh = () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ['finance-summary'] }),
    queryClient.invalidateQueries({ queryKey: ['finance-payments'] }),
    queryClient.invalidateQueries({ queryKey: ['finance-refunds'] }),
  ]);
  const requestRefund = useMutation({
    mutationFn: (request: RefundRequest & { paymentId: number }) => api.post(`${financeUrl}/refunds`, request),
    onSuccess: async () => {
      message.success('Đã tạo yêu cầu hoàn tiền');
      setRefundPayment(undefined);
      await refresh();
    },
    onError: error => message.error(errorDetail(error, 'Không thể tạo yêu cầu hoàn tiền')),
  });
  const decideRefund = useMutation({
    mutationFn: ({ id, status, note }: { id: number; status: RefundDecision; note: string }) =>
      api.post<Refund>(`${financeUrl}/refunds/${id}/status`, { status, note }),
    onSuccess: async ({ data }) => {
      message.success(data?.bookingCancellation && data.status === 'COMPLETED'
        ? 'Đã ghi nhận hoàn tiền, hủy vé và trả ghế' : 'Đã cập nhật hoàn tiền');
      setDecision(undefined);
      await refresh();
      if (data?.bookingCancellation && data.status === 'COMPLETED') {
        await Promise.all(['admin-bookings', 'admin-trips', 'admin-tickets', 'trip-inventory'].map(key =>
          queryClient.invalidateQueries({ queryKey: [key] })));
      }
    },
    onError: error => message.error(errorDetail(error, 'Không thể cập nhật hoàn tiền')),
  });

  const paymentColumns: FinanceColumn<Payment>[] = [
    { key: 'booking', title: 'Mã đặt vé', render: payment => (
      <div className="ops-cell">
        <strong>{payment.bookingCode}</strong>
        <span>{payment.customerName}</span>
        {payment.transactionId && <span className="ops-detail">Mã giao dịch {payment.transactionId}</span>}
      </div>
    ) },
    { key: 'method', title: 'Phương thức', width: 110, render: payment =>
      <Tag className="ops-status">{paymentMethods[payment.method] ?? 'Khác'}</Tag> },
    { key: 'amount', title: 'Số tiền', width: 150, render: payment => (
      <div className="ops-cell">
        <strong>{money(payment.amount)}</strong>
        {payment.status === 'SUCCESS' && <span className="ops-detail">Có thể hoàn {money(payment.refundableAmount)}</span>}
      </div>
    ) },
    { key: 'time', title: 'Thời gian', width: 134, render: payment => dateTime(payment.paymentTime) },
    { key: 'status', title: 'Trạng thái', width: 140, render: payment => statusTag(paymentStatuses[payment.status]) },
    { key: 'actions', title: 'Thao tác', width: 156, render: payment => (
      <Button size="small" icon={<PlusOutlined />} disabled={payment.status !== 'SUCCESS' || payment.refundableAmount <= 0}
        onClick={() => {
          refundForm.setFieldsValue({ amount: payment.refundableAmount, reason: '' });
          setRefundPayment(payment);
        }}>
        Yêu cầu hoàn tiền
      </Button>
    ) },
  ];

  const chooseDecision = (refund: Refund, status: RefundDecision) => {
    decisionForm.setFieldsValue({ note: '' });
    setDecision({ refund, status });
  };

  const refundColumns: FinanceColumn<Refund>[] = [
    { key: 'booking', title: 'Mã đặt vé', width: 138, render: refund => (
      <div className="ops-cell">
        <strong>{refund.bookingCode}</strong>
        {refund.bookingCancellation && <span className="ops-detail">Khách yêu cầu hủy vé</span>}
      </div>
    ) },
    { key: 'amount', title: 'Số tiền', width: 124, render: refund => money(refund.amount) },
    { key: 'reason', title: 'Lý do', render: refund => (
      <div className="ops-cell">
        {refund.reason}
        {refund.decisionNote && <span className="ops-detail">Ghi chú · {refund.decisionNote}</span>}
      </div>
    ) },
    { key: 'time', title: 'Yêu cầu lúc', width: 134, render: refund => dateTime(refund.requestedAt) },
    { key: 'status', title: 'Trạng thái', width: 126, render: refund => statusTag(refundStatuses[refund.status]) },
    { key: 'actions', title: 'Thao tác', width: 165, render: refund => (
      <div className="finance-actions">
        {refund.status === 'REQUESTED' && <>
          <Button size="small" type="primary" icon={<CheckOutlined />} onClick={() => chooseDecision(refund, 'APPROVED')}>Duyệt</Button>
          <Button size="small" danger icon={<CloseOutlined />} onClick={() => chooseDecision(refund, 'REJECTED')}>Từ chối</Button>
        </>}
        {refund.status === 'APPROVED' && (
          <Button size="small" type="primary" icon={<DollarOutlined />} onClick={() => chooseDecision(refund, 'COMPLETED')}>
            Ghi nhận đã hoàn
          </Button>
        )}
        {(refund.status === 'REJECTED' || refund.status === 'COMPLETED') && <span className="ops-detail">—</span>}
      </div>
    ) },
  ];

  const data = summary.data;
  const metrics = [
    { label: 'Doanh thu gộp', value: data && money(data.successfulRevenue) },
    { label: 'Đã hoàn tiền', value: data && money(data.completedRefunds) },
    { label: 'Doanh thu ròng', value: data && money(data.netRevenue), featured: true },
    { label: 'Giao dịch thành công', value: data && numberFormat.format(data.successfulPayments) },
    { label: 'Hoàn tiền chờ duyệt', value: data && numberFormat.format(data.pendingRefunds) },
  ];

  return (
    <section className="finance-page ops-responsive">
      <div className="page-heading">
        <Typography.Title level={2}>Tài chính & hoàn tiền</Typography.Title>
      </div>

      {summary.isError && <Alert className="finance-summary-error" type="warning" showIcon message="Không thể tải số liệu tổng quan." />}
      <dl className="finance-metrics" aria-label="Tổng quan tài chính" aria-busy={summary.isLoading}>
        {metrics.map(metric => (
          <div className={metric.featured ? 'finance-metric finance-metric-net' : 'finance-metric'} key={metric.label}>
            <dt>{metric.label}</dt>
            <dd>{metric.value ?? '—'}</dd>
          </div>
        ))}
      </dl>

      <Tabs className="finance-tabs" items={[
        {
          key: 'payments',
          label: 'Thanh toán',
          children: <>
            <div className="ops-toolbar finance-toolbar">
              <Input.Search className="ops-search" aria-label="Tìm giao dịch" allowClear
                placeholder="Mã đặt vé, khách hàng, giao dịch" onSearch={value => {
                  setSearch(value.trim());
                  setPaymentPage(0);
                }} />
              <Select aria-label="Trạng thái thanh toán" allowClear placeholder="Trạng thái" value={paymentStatus}
                onChange={value => { setPaymentStatus(value); setPaymentPage(0); }} options={statusOptions(paymentStatuses)} />
              <Select aria-label="Phương thức thanh toán" allowClear placeholder="Phương thức" value={method}
                onChange={value => { setMethod(value); setPaymentPage(0); }}
                options={Object.entries(paymentMethods).map(([value, label]) => ({ value, label }))} />
              <Button icon={<ReloadOutlined />} loading={payments.isFetching && !payments.isLoading}
                onClick={() => { void refresh(); }}>Làm mới</Button>
            </div>
            <FinanceResults result={payments} columns={paymentColumns} page={paymentPage} onPageChange={setPaymentPage}
              emptyText="Không tìm thấy giao dịch" />
          </>,
        },
        {
          key: 'refunds',
          label: data?.pendingRefunds ? `Hoàn tiền (${data.pendingRefunds})` : 'Hoàn tiền',
          children: <>
            <div className="ops-toolbar finance-toolbar">
              <Select className="finance-refund-filter" aria-label="Trạng thái hoàn tiền" allowClear
                placeholder="Trạng thái hoàn tiền" value={refundStatus} options={statusOptions(refundStatuses)}
                onChange={value => { setRefundStatus(value); setRefundPage(0); }} />
              <Button icon={<ReloadOutlined />} loading={refunds.isFetching && !refunds.isLoading}
                onClick={() => { void refresh(); }}>Làm mới</Button>
            </div>
            <FinanceResults result={refunds} columns={refundColumns} page={refundPage} onPageChange={setRefundPage}
              emptyText="Không tìm thấy yêu cầu hoàn tiền" />
          </>,
        },
      ]} />

      <Modal title="Yêu cầu hoàn tiền" open={!!refundPayment} forceRender onCancel={() => setRefundPayment(undefined)}
        okText="Tạo yêu cầu" cancelText="Hủy" confirmLoading={requestRefund.isPending} onOk={() => refundForm.submit()}>
        <p className="ops-detail">{refundPayment?.bookingCode} · Có thể hoàn {refundPayment && money(refundPayment.refundableAmount)}</p>
        <Form form={refundForm} layout="vertical" onFinish={values => {
          if (refundPayment && !requestRefund.isPending) requestRefund.mutate({
            paymentId: refundPayment.id, amount: values.amount, reason: values.reason.trim(),
          });
        }}>
          <Form.Item name="amount" label="Số tiền (₫)"
            rules={[
              { required: true, message: 'Nhập số tiền cần hoàn' },
              { type: 'number', min: 1, max: refundPayment?.refundableAmount, message: 'Nhập số tiền trong giới hạn có thể hoàn' },
            ]}>
            <InputNumber min={1} max={refundPayment?.refundableAmount} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="reason" label="Lý do" rules={[{ required: true, whitespace: true, message: 'Nhập lý do hoàn tiền' }]}>
            <Input.TextArea rows={3} maxLength={500} showCount />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title={decision && decisionTitles[decision.status]} open={!!decision} forceRender onCancel={() => setDecision(undefined)}
        okText="Xác nhận" cancelText="Hủy" okButtonProps={{ danger: decision?.status === 'REJECTED' }}
        confirmLoading={decideRefund.isPending} onOk={() => decisionForm.submit()}>
        <p className="ops-detail">{decision?.refund.bookingCode} · {decision && money(decision.refund.amount)}</p>
        {decision?.refund.bookingCancellation && <>
          {decision.refund.transactionId && <p className="ops-detail">Mã giao dịch VNPay {decision.refund.transactionId}</p>}
          {decision.refund.merchantReference && <p className="ops-detail">Mã tham chiếu {decision.refund.merchantReference}</p>}
          {decision.status === 'APPROVED' && <p>Sau khi duyệt, mã QR tạm ngừng sử dụng. Ghế được giữ đến khi ghi nhận hoàn tiền.</p>}
          {decision.status === 'REJECTED' && <p>Khách sẽ thấy ghi chú từ chối trong mục Vé của tôi.</p>}
          {decision.status === 'COMPLETED' && <p>Xác nhận hoàn tiền sẽ đồng thời hủy vé và trả ghế.</p>}
        </>}
        {decision?.status === 'COMPLETED' && <p>Chỉ xác nhận sau khi khách đã nhận khoản hoàn tiền.</p>}
        <Form form={decisionForm} layout="vertical" onFinish={({ note }) => {
          if (decision && !decideRefund.isPending) decideRefund.mutate({ id: decision.refund.id, status: decision.status, note: note.trim() });
        }}>
          <Form.Item name="note" label="Ghi chú" rules={[{ required: true, whitespace: true, message: 'Nhập ghi chú xử lý' }]}>
            <Input.TextArea rows={3} maxLength={500} showCount />
          </Form.Item>
        </Form>
      </Modal>
    </section>
  );
}
