package com.example.busbookingmanagement.application.dto.admin;

import java.math.BigDecimal;
import java.util.List;

public record AdminReportSummary(BigDecimal revenue, long bookings, long tickets, long cancelledBookings,
        long activeTrips, List<Breakdown> paymentMethods, List<Breakdown> bookingStatuses) {
    public record Breakdown(String label, BigDecimal amount, long count) { }
}
