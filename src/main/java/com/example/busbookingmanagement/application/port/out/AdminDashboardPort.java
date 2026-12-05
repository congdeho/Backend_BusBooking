package com.example.busbookingmanagement.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AdminDashboardPort {
    record Summary(BigDecimal revenue, long bookings, long tickets, long activeTrips,
                   long availableBuses, long availableDrivers) { }
    record Revenue(LocalDate date, BigDecimal amount, long transactions) { }
    record Occupancy(long totalSeats, long bookedSeats, long heldSeats, long blockedSeats) { }
    record TripPerformance(String route, long trips, long totalSeats, long bookedSeats) { }
    record Alert(String type, String severity, String title, String detail,
                 String resourceType, Long resourceId) { }

    Summary summary();
    List<Revenue> revenue(int days);
    Occupancy occupancy();
    List<TripPerformance> tripPerformance();
    List<Alert> alerts();
}
