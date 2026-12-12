package com.example.busbookingmanagement.application.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class AdminDashboardDetail {
    private AdminDashboardDetail() { }

    public record RevenuePoint(LocalDate date, BigDecimal amount, long transactions) { }
    public record Occupancy(long totalSeats, long bookedSeats, long heldSeats, long blockedSeats,
                            BigDecimal occupancyRate) { }
    public record TripPerformance(long routeId, String route, long trips, long totalSeats, long bookedSeats,
                                  BigDecimal occupancyRate) { }
    public record Alert(String type, String severity, String title, String detail,
                        String resourceType, Long resourceId) { }
    public record Alerts(List<Alert> content, long total) { }
}
