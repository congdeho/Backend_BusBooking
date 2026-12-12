package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.admin.AdminDashboardSummary;
import com.example.busbookingmanagement.application.dto.admin.AdminDashboardDetail;
import com.example.busbookingmanagement.application.port.out.AdminDashboardPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {
    private final AdminDashboardPort dashboard;

    @Transactional(readOnly = true)
    public AdminDashboardSummary summary() {
        AdminDepotAccess.requireGlobal();
        var value = dashboard.summary();
        return new AdminDashboardSummary(value.revenue(), value.bookings(), value.tickets(), value.activeTrips(),
                value.availableBuses(), value.availableDrivers());
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardDetail.RevenuePoint> revenue(int days) {
        AdminDepotAccess.requireGlobal();
        int safeDays = Math.max(1, Math.min(days, 90));
        return dashboard.revenue(safeDays).stream()
                .map(x -> new AdminDashboardDetail.RevenuePoint(x.date(), x.amount(), x.transactions())).toList();
    }

    @Transactional(readOnly = true)
    public AdminDashboardDetail.Occupancy occupancy() {
        AdminDepotAccess.requireGlobal();
        var value = dashboard.occupancy();
        var rate = value.totalSeats() == 0 ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(value.bookedSeats()).multiply(java.math.BigDecimal.valueOf(100))
                .divide(java.math.BigDecimal.valueOf(value.totalSeats()), 2, java.math.RoundingMode.HALF_UP);
        return new AdminDashboardDetail.Occupancy(value.totalSeats(), value.bookedSeats(), value.heldSeats(), value.blockedSeats(), rate);
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardDetail.TripPerformance> tripPerformance() {
        AdminDepotAccess.requireGlobal();
        return dashboard.tripPerformance().stream().map(x -> {
            var rate = x.totalSeats() == 0 ? java.math.BigDecimal.ZERO
                    : java.math.BigDecimal.valueOf(x.bookedSeats()).multiply(java.math.BigDecimal.valueOf(100))
                    .divide(java.math.BigDecimal.valueOf(x.totalSeats()), 2, java.math.RoundingMode.HALF_UP);
            return new AdminDashboardDetail.TripPerformance(x.route(), x.trips(), x.totalSeats(), x.bookedSeats(), rate);
        }).toList();
    }

    @Transactional(readOnly = true)
    public AdminDashboardDetail.Alerts alerts() {
        AdminDepotAccess.requireGlobal();
        var content = dashboard.alerts().stream().map(x -> new AdminDashboardDetail.Alert(x.type(), x.severity(), x.title(),
                x.detail(), x.resourceType(), x.resourceId())).toList();
        return new AdminDashboardDetail.Alerts(content, content.size());
    }
}
