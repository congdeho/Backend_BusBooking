import { Tag } from 'antd';

export type StatusMap = Readonly<Record<string, { label: string; color?: string }>>;

export const operationStatuses: StatusMap = {
  ACTIVE: { label: 'Đang hoạt động', color: 'green' },
  INACTIVE: { label: 'Ngừng hoạt động', color: 'orange' },
  ARCHIVED: { label: 'Đã lưu trữ' },
  DRAFT: { label: 'Bản nháp' },
};

export const fleetStatuses: StatusMap = {
  ACTIVE: operationStatuses.ACTIVE,
  MAINTENANCE: { label: 'Đang bảo trì', color: 'orange' },
  INACTIVE: operationStatuses.INACTIVE,
  RETIRED: { label: 'Ngừng khai thác' },
};

export const driverStatuses: StatusMap = {
  ACTIVE: operationStatuses.ACTIVE,
  ON_LEAVE: { label: 'Đang nghỉ phép', color: 'blue' },
  SUSPENDED: { label: 'Tạm đình chỉ', color: 'red' },
  INACTIVE: operationStatuses.INACTIVE,
};

export const shiftStatuses: StatusMap = {
  PLANNED: { label: 'Đã lên lịch', color: 'blue' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'green' },
  COMPLETED: { label: 'Đã hoàn tất', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
};

export const leaveStatuses: StatusMap = {
  PENDING: { label: 'Chờ duyệt', color: 'orange' },
  APPROVED: { label: 'Đã duyệt', color: 'green' },
  REJECTED: { label: 'Đã từ chối', color: 'red' },
  CANCELLED: { label: 'Đã hủy' },
};

export const accountStatuses: StatusMap = {
  ACTIVE: operationStatuses.ACTIVE,
  INACTIVE: { label: 'Đã khóa', color: 'red' },
};

export const bookingStatuses: StatusMap = {
  PENDING: { label: 'Chờ thanh toán', color: 'orange' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'green' },
  COMPLETED: { label: 'Đã hoàn tất', color: 'blue' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
  EXPIRED: { label: 'Đã hết hạn' },
};

export const paymentStatuses: StatusMap = {
  PENDING: { label: 'Chờ thanh toán', color: 'orange' },
  SUCCESS: { label: 'Thành công', color: 'green' },
  FAILED: { label: 'Thất bại', color: 'red' },
};

export const refundStatuses: StatusMap = {
  REQUESTED: { label: 'Chờ duyệt', color: 'orange' },
  APPROVED: { label: 'Đã duyệt', color: 'blue' },
  REJECTED: { label: 'Đã từ chối', color: 'red' },
  COMPLETED: { label: 'Đã hoàn tiền', color: 'green' },
};

export const ticketStatuses: StatusMap = {
  BOOKED: { label: 'Đã đặt', color: 'blue' },
  ISSUED: { label: 'Đã phát hành', color: 'blue' },
  CHECKED_IN: { label: 'Đã xác nhận có mặt', color: 'cyan' },
  BOARDED: { label: 'Đã lên xe', color: 'geekblue' },
  USED: { label: 'Đã hoàn tất chuyến', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
  REFUNDED: { label: 'Đã hoàn tiền', color: 'red' },
  NO_SHOW: { label: 'Vắng mặt', color: 'orange' },
};

export const tripStatuses: StatusMap = {
  DRAFT: operationStatuses.DRAFT,
  OPEN_FOR_SALE: { label: 'Đang mở bán', color: 'green' },
  BOARDING: { label: 'Đang đón khách', color: 'blue' },
  DEPARTED: { label: 'Đã khởi hành', color: 'cyan' },
  ARRIVED: { label: 'Đã đến nơi' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
  SCHEDULED: { label: 'Đã lên lịch', color: 'blue' },
  DELAYED: { label: 'Trễ chuyến', color: 'orange' },
  COMPLETED: { label: 'Đã hoàn tất' },
};

export const paymentMethods: StatusMap = {
  VNPAY: { label: 'VNPay' },
  CASH: { label: 'Tiền mặt' },
  CARD: { label: 'Thẻ' },
};

export const maintenanceStatuses: StatusMap = {
  DRAFT: operationStatuses.DRAFT,
  SCHEDULED: { label: 'Đã lên lịch', color: 'blue' },
  IN_PROGRESS: { label: 'Đang thực hiện', color: 'orange' },
  COMPLETED: { label: 'Đã hoàn tất', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
};

export const promotionStatuses: StatusMap = {
  DRAFT: operationStatuses.DRAFT,
  ACTIVE: { label: 'Đang áp dụng', color: 'green' },
  INACTIVE: { label: 'Tạm dừng', color: 'orange' },
  EXPIRED: { label: 'Đã hết hạn', color: 'orange' },
  ARCHIVED: operationStatuses.ARCHIVED,
};

export const supportStatuses: StatusMap = {
  OPEN: { label: 'Mới', color: 'blue' },
  IN_PROGRESS: { label: 'Đang xử lý', color: 'orange' },
  WAITING_CUSTOMER: { label: 'Chờ khách hàng', color: 'gold' },
  RESOLVED: { label: 'Đã giải quyết', color: 'green' },
  CLOSED: { label: 'Đã đóng' },
};

function statusEntry(statuses: StatusMap, value?: string | null) {
  return typeof value === 'string' ? statuses[value.trim().toUpperCase()] : undefined;
}

export function statusLabel(statuses: StatusMap, value?: string | null) {
  return statusEntry(statuses, value)?.label ?? 'Chưa xác định';
}

export function statusOptions(statuses: StatusMap, values = Object.keys(statuses)) {
  return values.map(value => ({ value, label: statusLabel(statuses, value) }));
}

export function StatusTag({ statuses, value }: { statuses: StatusMap; value?: string | null }) {
  return <Tag className="ops-status" color={statusEntry(statuses, value)?.color}>{statusLabel(statuses, value)}</Tag>;
}
