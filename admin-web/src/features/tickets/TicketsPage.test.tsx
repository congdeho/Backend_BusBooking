// @vitest-environment jsdom

import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import { TicketsPage } from './TicketsPage';

const { get } = vi.hoisted(() => ({ get: vi.fn() }));

vi.mock('../../shared/api/client', () => ({ api: { get } }));
vi.mock('../../shared/auth/AuthContext', () => ({
  useAuth: () => ({ user: { role: 'ADMIN', permissions: [] } }),
}));

afterEach(() => {
  cleanup();
  get.mockReset();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

test('filters tickets by the selected trip and clears that filter', async () => {
  vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({
    matches: false,
    addListener: vi.fn(),
    removeListener: vi.fn(),
  }));
  const getStyle = window.getComputedStyle.bind(window);
  vi.spyOn(window, 'getComputedStyle').mockImplementation(element => getStyle(element));

  const trip = {
    tripId: 323,
    routeName: 'TP.HCM → Đà Lạt',
    licensePlate: '51B-12345',
    departureTime: '2026-12-11T17:30:00',
  };
  const selectedTicket = {
    ticketId: 1,
    ticketCode: 'TK-DA-LAT',
    bookingCode: 'BK-001',
    passengerName: 'Khách Đà Lạt',
    seatNumber: 'A01',
    price: 320000,
    status: 'ISSUED',
    trip,
    canRotateQr: true,
  };
  const otherTicket = {
    ...selectedTicket,
    ticketId: 2,
    ticketCode: 'TK-CAN-THO',
    trip: { ...trip, tripId: 324, routeName: 'TP.HCM → Cần Thơ' },
  };

  get.mockImplementation(async (path: string, config?: { params: { tripId?: number } }) => {
    if (path === '/api/schedules') {
      return { data: [{ ...trip, scheduleId: trip.tripId, startPoint: 'TP.HCM', endPoint: 'Đà Lạt' }] };
    }
    const content = config?.params.tripId === trip.tripId ? [selectedTicket] : [selectedTicket, otherTicket];
    return { data: { content, totalElements: content.length } };
  });

  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={queryClient}><TicketsPage /></QueryClientProvider>);

  const table = within(await screen.findByRole('table'));
  expect(table.getByText(otherTicket.ticketCode)).toBeDefined();
  const select = screen.getByRole('combobox', { name: 'Lọc vé theo chuyến xe' });
  fireEvent.mouseDown(select);
  fireEvent.change(select, { target: { value: '51B-12345' } });
  fireEvent.click(await screen.findByText(/^#323 · TP.HCM → Đà Lạt · 51B-12345/));

  await waitFor(() => {
    expect(get).toHaveBeenCalledWith('/api/admin/v1/tickets', {
      params: expect.objectContaining({ tripId: trip.tripId, page: 0 }),
    });
    expect(within(screen.getByRole('table')).queryByText(otherTicket.ticketCode)).toBeNull();
  });

  fireEvent.click(screen.getByRole('button', { name: 'Xóa lọc' }));
  expect(await within(await screen.findByRole('table')).findByText(otherTicket.ticketCode)).toBeDefined();
});
