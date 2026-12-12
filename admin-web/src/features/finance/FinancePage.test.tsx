// @vitest-environment jsdom

import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { FinancePage } from './FinancePage';

const { get, post } = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }));
vi.mock('../../shared/api/client', () => ({ api: { get, post } }));

const financeUrl = '/api/admin/v1/finance';
const paid = {
  id: 1, bookingCode: 'BK-001', customerName: 'Khách 1', amount: 640000, refundableAmount: 320000,
  method: 'VNPAY', status: 'SUCCESS', paymentTime: '2026-12-11T09:40:00', transactionId: '123456789',
};
const pending = { ...paid, id: 2, bookingCode: 'BK-002', status: 'PENDING', paymentTime: undefined };
const refund = { id: 3, bookingCode: 'BK-001', amount: 320000, reason: 'Khách yêu cầu', status: 'APPROVED' };

beforeEach(() => {
  vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addListener: vi.fn(), removeListener: vi.fn() }));
  const getStyle = window.getComputedStyle.bind(window);
  vi.spyOn(window, 'getComputedStyle').mockImplementation(element => getStyle(element));

  get.mockImplementation(async (path: string, options?: { params: { status?: string } }) => {
    if (path === `${financeUrl}/summary`) {
      return { data: { successfulRevenue: 4059000, completedRefunds: 0, netRevenue: 4059000, successfulPayments: 9, pendingRefunds: 1 } };
    }
    const rows = path === `${financeUrl}/payments` ? [paid, pending] : [refund];
    const status = options?.params.status;
    const content = status ? rows.filter(row => row.status === status) : rows;
    return { data: { content, totalElements: content.length } };
  });
  post.mockResolvedValue({ data: {} });

  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={queryClient}><FinancePage /></QueryClientProvider>);
});

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

test('keeps currency together and sends the API status key when filtering by its Vietnamese label', async () => {
  const table = await screen.findByRole('table');
  const summary = screen.getByLabelText('Tổng quan tài chính');
  expect(summary.textContent).toContain('4.059.000\u00a0₫');
  const row = within(table).getByRole('row', { name: /BK-002/ });
  expect(within(row).getByText('VNPay')).toBeDefined();
  expect(within(row).getByText('Chờ thanh toán')).toBeDefined();
  expect(within(row).queryByText(/Có thể hoàn/)).toBeNull();
  expect((within(row).getByRole('button', { name: /Yêu cầu hoàn tiền/ }) as HTMLButtonElement).disabled).toBe(true);

  fireEvent.mouseDown(screen.getByRole('combobox', { name: 'Trạng thái thanh toán' }));
  fireEvent.click(await screen.findByText('Thành công', { selector: '.ant-select-item-option-content' }));

  await waitFor(() => {
    expect(get).toHaveBeenCalledWith(`${financeUrl}/payments`, { params: expect.objectContaining({ status: 'SUCCESS', page: 0 }) });
    expect(within(screen.getByRole('table')).queryByText('BK-002')).toBeNull();
  });
}, 10000);

test('records a completed refund only after a handling note is entered', async () => {
  fireEvent.click(await screen.findByRole('tab', { name: 'Hoàn tiền (1)' }));
  const panel = within(screen.getByRole('tabpanel', { name: 'Hoàn tiền (1)' }));
  const table = within(await panel.findByRole('table'));
  expect(table.getByText('Đã duyệt')).toBeDefined();
  fireEvent.click(table.getByRole('button', { name: /Ghi nhận đã hoàn/ }));
  const dialog = within(await screen.findByRole('dialog'));
  expect(dialog.getByText('Ghi nhận đã hoàn tiền')).toBeDefined();

  fireEvent.click(dialog.getByRole('button', { name: 'Xác nhận' }));
  expect(await dialog.findByText('Nhập ghi chú xử lý')).toBeDefined();
  expect(post).not.toHaveBeenCalled();

  fireEvent.change(dialog.getByRole('textbox', { name: 'Ghi chú' }), { target: { value: 'Đã hoàn qua VNPay' } });
  fireEvent.click(dialog.getByRole('button', { name: 'Xác nhận' }));
  await waitFor(() => expect(post).toHaveBeenCalledWith(`${financeUrl}/refunds/3/status`, {
    status: 'COMPLETED', note: 'Đã hoàn qua VNPay',
  }));
}, 10000);
