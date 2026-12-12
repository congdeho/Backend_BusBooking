package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.admin.AdminDashboardDateFilter;
import com.example.busbookingmanagement.application.dto.admin.AdminDashboardSummary;
import com.example.busbookingmanagement.application.dto.admin.AdminDashboardDetail;
import com.example.busbookingmanagement.application.port.out.AdminDashboardPort;
import com.example.busbookingmanagement.application.port.out.AdminDashboardPort.DateRange;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {
    private static final int MAX_DAYS = 90;
    private final AdminDashboardPort dashboard;

    @Transactional(readOnly = true)
    public AdminDashboardSummary summary(AdminDashboardDateFilter filter) {
        AdminDepotAccess.requireGlobal();
        var value = dashboard.summary(dateRange(filter));
        return new AdminDashboardSummary(value.revenue(), value.bookings(), value.tickets(), value.activeTrips(),
                value.availableBuses(), value.availableDrivers());
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardDetail.RevenuePoint> revenue(int days, AdminDashboardDateFilter filter) {
        AdminDepotAccess.requireGlobal();
        var range = dateRange(filter);
        if (range == null) {
            var today = LocalDate.now(AdminDashboardPort.REPORT_ZONE);
            range = new DateRange(today.minusDays(Math.max(1, Math.min(days, MAX_DAYS)) - 1L), today);
        }
        return dashboard.revenue(range).stream()
                .map(x -> new AdminDashboardDetail.RevenuePoint(x.date(), x.amount(), x.transactions())).toList();
    }

    @Transactional(readOnly = true)
    public AdminDashboardDetail.Occupancy occupancy(AdminDashboardDateFilter filter) {
        AdminDepotAccess.requireGlobal();
        var value = dashboard.occupancy(dateRange(filter));
        var rate = value.totalSeats() == 0 ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(value.bookedSeats()).multiply(java.math.BigDecimal.valueOf(100))
                .divide(java.math.BigDecimal.valueOf(value.totalSeats()), 2, java.math.RoundingMode.HALF_UP);
        return new AdminDashboardDetail.Occupancy(value.totalSeats(), value.bookedSeats(), value.heldSeats(), value.blockedSeats(), rate);
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardDetail.TripPerformance> tripPerformance(AdminDashboardDateFilter filter) {
        AdminDepotAccess.requireGlobal();
        return dashboard.tripPerformance(dateRange(filter)).stream().map(x -> {
            var rate = x.totalSeats() == 0 ? java.math.BigDecimal.ZERO
                    : java.math.BigDecimal.valueOf(x.bookedSeats()).multiply(java.math.BigDecimal.valueOf(100))
                    .divide(java.math.BigDecimal.valueOf(x.totalSeats()), 2, java.math.RoundingMode.HALF_UP);
            return new AdminDashboardDetail.TripPerformance(x.routeId(), x.route(), x.trips(), x.totalSeats(), x.bookedSeats(), rate);
        }).toList();
    }

    private DateRange dateRange(AdminDashboardDateFilter filter) {
        if (filter.fromDate() == null && filter.toDate() == null) return null;
        if (filter.fromDate() == null || filter.toDate() == null) {
            throw new IllegalArgumentException("Hãy chọn cả ngày bắt đầu và ngày kết thúc");
        }
        try {
            var from = LocalDate.parse(filter.fromDate());
            var to = LocalDate.parse(filter.toDate());
            if (to.isBefore(from)) throw new IllegalArgumentException("Ngày kết thúc phải từ ngày bắt đầu trở đi");
            if (from.getYear() < 1000 || to.isAfter(LocalDate.of(9999, 12, 30))) {
                throw new IllegalArgumentException("Ngày nằm ngoài phạm vi hỗ trợ");
            }
            if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
                throw new IllegalArgumentException("Khoảng thời gian tối đa là 90 ngày");
            }
            return new DateRange(from, to);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Ngày phải có định dạng YYYY-MM-DD");
        }
    }

    @Transactional(readOnly = true)
    public AdminDashboardDetail.Alerts alerts() {
        AdminDepotAccess.requireGlobal();
        var content = dashboard.alerts().stream().map(x -> new AdminDashboardDetail.Alert(x.type(), x.severity(), x.title(),
                x.detail(), x.resourceType(), x.resourceId())).toList();
        return new AdminDashboardDetail.Alerts(content, content.size());
    }
}
