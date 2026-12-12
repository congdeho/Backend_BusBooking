package com.example.busbookingmanagement.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public interface AdminDashboardPort {
    ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    record DateRange(LocalDate from, LocalDate to) { }
    record Summary(BigDecimal revenue, long bookings, long tickets, long activeTrips,
                   long availableBuses, long availableDrivers) { }
    record Revenue(LocalDate date, BigDecimal amount, long transactions) { }
    record Occupancy(long totalSeats, long bookedSeats, long heldSeats, long blockedSeats) { }
    record TripPerformance(long routeId, String route, long trips, long totalSeats, long bookedSeats) { }
    record Alert(String type, String severity, String title, String detail,
                 String resourceType, Long resourceId) { }

    Summary summary(DateRange range);
    List<Revenue> revenue(DateRange range);
    Occupancy occupancy(DateRange range);
    List<TripPerformance> tripPerformance(DateRange range);
    List<Alert> alerts();
}
