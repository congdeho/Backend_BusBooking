// @vitest-environment jsdom

import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import { DashboardPage } from './DashboardPage';

const { get } = vi.hoisted(() => ({ get: vi.fn() }));
vi.mock('../../shared/api/client', () => ({ api: { get } }));

afterEach(() => {
  cleanup();
  get.mockReset();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

test('applies the selected period and sorts or searches the route performance table', async () => {
  vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({
    matches: false,
    addListener: vi.fn(),
    removeListener: vi.fn(),
  }));
  const getStyle = window.getComputedStyle.bind(window);
  vi.spyOn(window, 'getComputedStyle').mockImplementation(element => getStyle(element));

  const responses: Record<string, unknown> = {
    alerts: { content: [], total: 0 },
    summary: { totalRevenue: 0, totalBookings: 0, totalTickets: 0, activeTrips: 11, availableBuses: 5, availableDrivers: 8 },
    revenue: [],
    occupancy: { totalSeats: 32, bookedSeats: 14, heldSeats: 0, blockedSeats: 0, occupancyRate: 43.75 },
    'trip-performance': [
      { routeId: 1, route: 'TP.HCM → Đà Lạt', trips: 8, bookedSeats: 4, totalSeats: 16, occupancyRate: 25 },
      { routeId: 2, route: 'TP.HCM → Vũng Tàu', trips: 3, bookedSeats: 10, totalSeats: 16, occupancyRate: 62.5 },
    ],
  };
  get.mockImplementation(async (url: string) => ({ data: responses[url.split('/').pop()!] }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><DashboardPage /></QueryClientProvider>);
  const table = await screen.findByRole('table');

  const routeInFirstRow = () => within(within(table).getAllByRole('row')[1]).getAllByRole('cell')[0].textContent;
  expect(routeInFirstRow()).toBe('TP.HCM → Đà Lạt');
  fireEvent.click(within(table).getByRole('columnheader', { name: 'Lấp đầy' }));
  expect(routeInFirstRow()).toBe('TP.HCM → Đà Lạt');
  fireEvent.click(within(table).getByRole('columnheader', { name: 'Lấp đầy' }));
  expect(routeInFirstRow()).toBe('TP.HCM → Vũng Tàu');

  fireEvent.change(screen.getByRole('textbox', { name: 'Tìm tuyến trong bảng hiệu suất' }), { target: { value: 'vũng' } });
  expect(within(table).queryByText('TP.HCM → Đà Lạt')).toBeNull();

  fireEvent.mouseDown(screen.getByPlaceholderText('Từ ngày'));
  fireEvent.click(screen.getByPlaceholderText('Từ ngày'));
  fireEvent.click(await screen.findByText('7 ngày từ hôm nay'));

  await waitFor(() => {
    const params = get.mock.calls.filter(([url]) => url.endsWith('/revenue')).at(-1)?.[1]?.params;
    expect(params).toBeDefined();
    expect((Date.parse(params.toDate) - Date.parse(params.fromDate)) / 86_400_000).toBe(6);
    for (const endpoint of ['summary', 'revenue', 'occupancy', 'trip-performance']) {
      expect(get).toHaveBeenCalledWith('/api/admin/v1/dashboard/' + endpoint, { params });
    }
    expect(get.mock.calls.filter(([url]) => url.endsWith('/revenue'))).toHaveLength(2);
    expect(get.mock.calls.filter(([url]) => url.endsWith('/alerts'))).toHaveLength(1);
  });
});
