package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.AdminDashboardPort;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Date;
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

    @Override
    public Summary summary() {
        return new Summary(Optional.ofNullable(payments.sumSuccessfulAmount()).orElse(BigDecimal.ZERO),
                bookings.count(), tickets.count(),
                schedules.countByStatusIn(List.of(Schedule.Status.SCHEDULED, Schedule.Status.DELAYED,
                        Schedule.Status.OPEN_FOR_SALE, Schedule.Status.BOARDING, Schedule.Status.DEPARTED)),
                buses.countByStatus(BusStatus.ACTIVE), drivers.countByStatus(Driver.Status.ACTIVE));
    }

    @Override
    public List<Revenue> revenue(int days) {
        LocalDateTime from = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(days - 1L).atStartOfDay();
        Map<LocalDate, Revenue> values = new HashMap<>();
        for (Object[] row : payments.revenueByDay(from, from.plusDays(days))) {
            LocalDate date = row[0] instanceof LocalDate local ? local : ((Date) row[0]).toLocalDate();
            values.put(date, new Revenue(date, (BigDecimal) row[1], ((Number) row[2]).longValue()));
        }
        return java.util.stream.IntStream.range(0, days)
                .mapToObj(i -> from.toLocalDate().plusDays(i))
                .map(date -> values.getOrDefault(date, new Revenue(date, BigDecimal.ZERO, 0)))
                .toList();
    }

    @Override
    public Occupancy occupancy() {
        Object[] row = inventory.occupancyTotals().stream().findFirst().orElse(new Object[]{0L, 0L, 0L, 0L});
        return new Occupancy(number(row, 0), number(row, 1), number(row, 2), number(row, 3));
    }

    @Override
    public List<TripPerformance> tripPerformance() {
        return inventory.performanceByRoute().stream().limit(10)
                .map(row -> new TripPerformance(String.valueOf(row[0]), number(row, 1), number(row, 2), number(row, 3)))
                .toList();
    }

    @Override
    public List<Alert> alerts() {
        LocalDate threshold = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(30);
        List<Alert> result = new ArrayList<>();
        buses.findDocumentExpiryAlerts(threshold).stream().limit(20).forEach(bus -> result.add(new Alert(
                "VEHICLE_DOCUMENT", "WARNING", "Giấy tờ xe sắp hết hạn", bus.getLicensePlate(), "Bus", bus.getBusId())));
        drivers.findByLicenseExpiryBeforeAndStatus(threshold, Driver.Status.ACTIVE).stream().limit(20).forEach(driver -> result.add(new Alert(
                "DRIVER_LICENSE", "WARNING", "GPLX sắp hết hạn", driver.getFullName() + " · " + driver.getLicenseNumber(), "Driver", driver.getDriverId())));
        schedules.findUpcomingWithoutBusOrRoute(LocalDateTime.now(), LocalDateTime.now().plusDays(7)).stream().limit(20).forEach(trip -> result.add(new Alert(
                "TRIP_RESOURCE", "CRITICAL", "Chuyến thiếu tài nguyên", "Chuyến #" + trip.getScheduleId(), "Trip", trip.getScheduleId())));
        return result;
    }

    private long number(Object[] row, int index) { return row[index] == null ? 0 : ((Number) row[index]).longValue(); }
}
