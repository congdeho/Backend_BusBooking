package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.AdminDashboardPort;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Component
@RequiredArgsConstructor
public class AdminDashboardAdapter implements AdminDashboardPort {
    private final PaymentRepository payments;
    private final BookingRepository bookings;
    private final TicketRepository tickets;
    private final ScheduleRepository schedules;
    private final BusRepository buses;
    private final DriverRepository drivers;
    private final TripSeatInventoryRepository inventory;

    private static final List<Schedule.Status> ACTIVE_TRIP_STATUSES = List.of(Schedule.Status.SCHEDULED,
            Schedule.Status.DELAYED, Schedule.Status.OPEN_FOR_SALE, Schedule.Status.BOARDING, Schedule.Status.DEPARTED);

    @Override
    public Summary summary(DateRange range) {
        long availableBuses = buses.countByStatus(BusStatus.ACTIVE);
        long availableDrivers = drivers.countByStatus(Driver.Status.ACTIVE);
        if (range == null) {
            return new Summary(Optional.ofNullable(payments.sumSuccessfulAmount()).orElse(BigDecimal.ZERO),
                    bookings.count(), tickets.count(), schedules.countByStatusIn(ACTIVE_TRIP_STATUSES),
                    availableBuses, availableDrivers);
        }
        var from = range.from().atStartOfDay();
        var until = range.to().plusDays(1).atStartOfDay();
        var amount = revenue(range).stream().map(Revenue::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Summary(amount, bookings.countByBookingDateGreaterThanEqualAndBookingDateLessThan(from, until),
                tickets.countByIssuedAtGreaterThanEqualAndIssuedAtLessThan(
                        from.atZone(REPORT_ZONE).toInstant(), until.atZone(REPORT_ZONE).toInstant()),
                schedules.countByStatusInAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(ACTIVE_TRIP_STATUSES, from, until),
                availableBuses, availableDrivers);
    }

    @Override
    public List<Revenue> revenue(DateRange range) {
        var from = range.from();
        var until = range.to().plusDays(1);
        Map<LocalDate, Revenue> values = new HashMap<>();
        for (Object[] row : payments.revenueByDay(from.atStartOfDay(), until.atStartOfDay())) {
            LocalDate date = from.plusDays(number(row, 0));
            values.put(date, new Revenue(date, (BigDecimal) row[1], number(row, 2)));
        }
        return from.datesUntil(until)
                .map(date -> values.getOrDefault(date, new Revenue(date, BigDecimal.ZERO, 0)))
                .toList();
    }

    @Override
    public Occupancy occupancy(DateRange range) {
        Object[] row = inventory.occupancyTotals(start(range), end(range)).stream()
                .findFirst().orElse(new Object[]{0L, 0L, 0L, 0L});
        return new Occupancy(number(row, 0), number(row, 1), number(row, 2), number(row, 3));
    }

    @Override
    public List<TripPerformance> tripPerformance(DateRange range) {
        var rows = inventory.performanceByRoute(start(range), end(range)).stream();
        return (range == null ? rows.limit(10) : rows)
                .map(row -> new TripPerformance(number(row, 0), String.valueOf(row[1]), number(row, 2), number(row, 3), number(row, 4)))
                .toList();
    }

    @Override
    public List<Alert> alerts() {
        LocalDate threshold = LocalDate.now(REPORT_ZONE).plusDays(30);
        List<Alert> result = new ArrayList<>();
        buses.findDocumentExpiryAlerts(threshold).stream().limit(20).forEach(bus -> result.add(new Alert(
                "VEHICLE_DOCUMENT", "WARNING", "Giấy tờ xe sắp hết hạn", bus.getLicensePlate(), "Bus", bus.getBusId())));
        drivers.findByLicenseExpiryBeforeAndStatus(threshold, Driver.Status.ACTIVE).stream().limit(20).forEach(driver -> result.add(new Alert(
                "DRIVER_LICENSE", "WARNING", "GPLX sắp hết hạn", driver.getFullName() + " · " + driver.getLicenseNumber(), "Driver", driver.getDriverId())));
        schedules.findUpcomingWithoutBusOrRoute(LocalDateTime.now(), LocalDateTime.now().plusDays(7)).stream().limit(20).forEach(trip -> result.add(new Alert(
                "TRIP_RESOURCE", "CRITICAL", "Chuyến thiếu tài nguyên", "Chuyến #" + trip.getScheduleId(), "Trip", trip.getScheduleId())));
        return result;
    }

    private LocalDateTime start(DateRange range) {
        return range == null ? null : range.from().atStartOfDay();
    }

    private LocalDateTime end(DateRange range) {
        return range == null ? null : range.to().plusDays(1).atStartOfDay();
    }

    private long number(Object[] row, int index) { return row[index] == null ? 0 : ((Number) row[index]).longValue(); }
}
