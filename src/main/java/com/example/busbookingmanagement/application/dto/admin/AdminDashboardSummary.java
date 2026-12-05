package com.example.busbookingmanagement.application.dto.admin;

import java.math.BigDecimal;

public record AdminDashboardSummary(
        BigDecimal totalRevenue,
        long totalBookings,
        long totalTickets,
        long activeTrips,
        long availableBuses,
        long availableDrivers
) {
}
