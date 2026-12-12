import { expect, test } from 'vitest';
import {
  accountStatuses, driverStatuses, fleetStatuses, operationStatuses, paymentStatuses, shiftStatuses, statusLabel, statusOptions,
} from './status';

test('uses labels appropriate to the kind of status', () => {
  expect(statusLabel(operationStatuses, 'ACTIVE')).toBe('Đang hoạt động');
  expect(statusLabel(accountStatuses, 'INACTIVE')).toBe('Đã khóa');
  expect(statusLabel(fleetStatuses, 'INACTIVE')).toBe('Ngừng hoạt động');
  expect(statusLabel(driverStatuses, 'ON_LEAVE')).toBe('Đang nghỉ phép');
  expect(statusLabel(shiftStatuses, 'PLANNED')).toBe('Đã lên lịch');
  expect(statusLabel(paymentStatuses, 'success')).toBe('Thành công');
  expect(statusLabel(fleetStatuses, 'FUTURE_STATE')).toBe('Chưa xác định');
});

test('status selections keep the backend codes and allowed choices', () => {
  expect(statusOptions(operationStatuses, ['ACTIVE', 'INACTIVE'])).toEqual([
    { value: 'ACTIVE', label: 'Đang hoạt động' },
    { value: 'INACTIVE', label: 'Ngừng hoạt động' },
  ]);
});
