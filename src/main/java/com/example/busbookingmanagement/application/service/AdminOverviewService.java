package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.AdminOverviewResponse;
import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Payment;
import com.example.busbookingmanagement.domain.model.Schedule;
import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BusRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PaymentRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ScheduleRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TicketRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class AdminOverviewService {

    private static final int RECENT_LIMIT = 10;
    private static final int REVENUE_DAYS = 30;

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;
    private final BusRepository busRepository;
    private final ScheduleRepository scheduleRepository;

    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        List<Booking> bookings = bookingRepository.findAll();
        List<Payment> payments = paymentRepository.findAll();
        List<Ticket> tickets = ticketRepository.findAll();
        long totalBuses = 0L;
        try {
            totalBuses = busRepository.count();
        } catch (Exception ignored) {
            // Preserve the dashboard's best-effort behavior when bus data is unavailable.
        }

        return AdminOverviewResponse.builder()
                .stats(AdminOverviewResponse.Stats.builder()
                        .totalUsers(userRepository.count())
                        .totalBookings(bookingRepository.count())
                        .totalPayments(paymentRepository.count())
                        .totalTickets(ticketRepository.count())
                        .totalBuses(totalBuses)
                        .build())
                .recentBookings(recentBookings(bookings))
                .recentUsers(recentUsers())
                .recentPayments(recentPayments(payments))
                .recentTickets(recentTickets(tickets))
                .totalRevenue(successfulRevenue(payments))
                .revenueTimeSeries(revenueSeries(payments))
                .busTypeDistribution(busTypeDistribution(tickets))
                .topSchedules(topSchedules(payments))
                .build();
    }

    private List<AdminOverviewResponse.BookingItem> recentBookings(List<Booking> bookings) {
        return bookings.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Booking::getBookingDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(booking -> AdminOverviewResponse.BookingItem.builder()
                        .bookingId(booking.getBookingId())
                        .status(booking.getStatus() != null ? booking.getStatus().name() : null)
                        .finalAmount(booking.getFinalAmount())
                        .bookingDate(booking.getBookingDate())
                        .userId(booking.getUser() != null ? booking.getUser().getUserId() : null)
                        .userName(booking.getUser() != null ? booking.getUser().getFullName() : null)
                        .build())
                .toList();
    }

    private List<AdminOverviewResponse.UserItem> recentUsers() {
        return userRepository.findAll().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(
                        user -> user.getUserId(),
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(user -> AdminOverviewResponse.UserItem.builder()
                        .userId(user.getUserId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .phone(user.getPhone())
                        .build())
                .toList();
    }

    private List<AdminOverviewResponse.PaymentItem> recentPayments(List<Payment> payments) {
        return payments.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Payment::getPaymentTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(payment -> AdminOverviewResponse.PaymentItem.builder()
                        .paymentId(payment.getPaymentId())
                        .method(payment.getMethod() != null ? payment.getMethod().name() : null)
                        .amount(payment.getAmount() == null ? null : payment.getAmount().doubleValue())
                        .status(payment.getStatus() != null ? payment.getStatus().name() : null)
                        .paymentTime(payment.getPaymentTime())
                        .build())
                .toList();
    }

    private List<AdminOverviewResponse.TicketItem> recentTickets(List<Ticket> tickets) {
        return tickets.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Ticket::getTicketId,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(ticket -> AdminOverviewResponse.TicketItem.builder()
                        .ticketId(ticket.getTicketId())
                        .bookingId(ticket.getBooking() != null ? ticket.getBooking().getBookingId() : null)
                        .seatId(ticket.getSeat() != null ? ticket.getSeat().getSeatId() : null)
                        .status(ticket.getStatus() != null ? ticket.getStatus().name() : null)
                        .build())
                .toList();
    }

    private double successfulRevenue(List<Payment> payments) {
        return payments.stream()
                .filter(Objects::nonNull)
                .filter(payment -> payment.getStatus() == Payment.Status.SUCCESS)
                .mapToDouble(payment -> payment.getAmount() != null ? payment.getAmount().doubleValue() : 0.0)
                .sum();
    }

    private List<AdminOverviewResponse.TimeSeriesPoint> revenueSeries(List<Payment> payments) {
        LocalDate today = LocalDate.now();
        Map<LocalDate, Double> revenueByDate = payments.stream()
                .filter(payment -> payment != null
                        && payment.getStatus() == Payment.Status.SUCCESS
                        && payment.getPaymentTime() != null)
                .collect(Collectors.groupingBy(
                        payment -> payment.getPaymentTime().toLocalDate(),
                        Collectors.summingDouble(payment -> payment.getAmount() != null ? payment.getAmount().doubleValue() : 0.0)));

        return IntStream.range(0, REVENUE_DAYS)
                .mapToObj(index -> today.minusDays(REVENUE_DAYS - 1L - index))
                .map(date -> AdminOverviewResponse.TimeSeriesPoint.builder()
                        .date(date)
                        .value(revenueByDate.getOrDefault(date, 0.0))
                        .build())
                .toList();
    }

    private List<AdminOverviewResponse.BusTypeStat> busTypeDistribution(List<Ticket> tickets) {
        Map<String, Long> counts = tickets.stream()
                .filter(Objects::nonNull)
                .map(ticket -> ticket.getSeat() != null && ticket.getSeat().getBus() != null
                        ? ticket.getSeat().getBus().getBusType()
                        : "UNKNOWN")
                .collect(Collectors.groupingBy(type -> type, Collectors.counting()));

        long total = tickets.size();
        return counts.entrySet().stream()
                .map(entry -> AdminOverviewResponse.BusTypeStat.builder()
                        .busType(entry.getKey())
                        .count(entry.getValue())
                        .percent(total == 0 ? 0.0 : 100.0 * entry.getValue() / total)
                        .build())
                .toList();
    }

    private List<AdminOverviewResponse.TopSchedule> topSchedules(List<Payment> payments) {
        Map<Long, Double> revenueBySchedule = payments.stream()
                .filter(payment -> payment != null
                        && payment.getStatus() == Payment.Status.SUCCESS
                        && payment.getBooking() != null
                        && payment.getBooking().getSchedule() != null)
                .collect(Collectors.groupingBy(
                        payment -> payment.getBooking().getSchedule().getScheduleId(),
                        Collectors.summingDouble(payment -> payment.getAmount() != null ? payment.getAmount().doubleValue() : 0.0)));

        return revenueBySchedule.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(RECENT_LIMIT)
                .map(entry -> toTopSchedule(entry.getKey(), entry.getValue()))
                .toList();
    }

    private AdminOverviewResponse.TopSchedule toTopSchedule(Long scheduleId, Double revenue) {
        Schedule schedule = scheduleRepository.findById(scheduleId).orElse(null);
        String route = schedule != null && schedule.getRoute() != null
                ? schedule.getRoute().getStartPoint() + " - " + schedule.getRoute().getEndPoint()
                : null;
        return AdminOverviewResponse.TopSchedule.builder()
                .scheduleId(scheduleId)
                .route(route)
                .revenue(revenue)
                .build();
    }
}
