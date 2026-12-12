package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.dto.admin.AdminDashboardDateFilter;
import com.example.busbookingmanagement.application.dto.admin.AdminDashboardSummary;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import com.example.busbookingmanagement.application.dto.admin.AdminDashboardDetail;
import com.example.busbookingmanagement.application.service.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@RestController
@RequestMapping("/api/admin/v1/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {
    private final AdminDashboardService service;

    @GetMapping("/summary")
    @Operation(summary = "Chỉ số tổng quan", description = "Có thể lọc theo fromDate và toDate, bao gồm hai ngày. Gửi cả hai ngày theo YYYY-MM-DD, tối đa 90 ngày.")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardSummary summary(@ParameterObject AdminDashboardDateFilter filter) {
        return service.summary(filter);
    }

    @GetMapping("/revenue")
    @Operation(summary = "Doanh thu theo ngày", description = "Có thể lọc theo fromDate và toDate, bao gồm hai ngày. Gửi cả hai ngày theo YYYY-MM-DD, tối đa 90 ngày.")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<AdminDashboardDetail.RevenuePoint> revenue(@RequestParam(defaultValue = "14") int days,
                                                              @ParameterObject AdminDashboardDateFilter filter) {
        return service.revenue(days, filter);
    }

    @GetMapping("/occupancy")
    @Operation(summary = "Tỷ lệ lấp đầy theo ngày khởi hành", description = "Có thể lọc theo fromDate và toDate, bao gồm hai ngày. Gửi cả hai ngày theo YYYY-MM-DD, tối đa 90 ngày.")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardDetail.Occupancy occupancy(@ParameterObject AdminDashboardDateFilter filter) {
        return service.occupancy(filter);
    }

    @GetMapping("/trip-performance")
    @Operation(summary = "Hiệu suất tuyến theo ngày khởi hành", description = "Có thể lọc theo fromDate và toDate, bao gồm hai ngày. Gửi cả hai ngày theo YYYY-MM-DD, tối đa 90 ngày.")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<AdminDashboardDetail.TripPerformance> tripPerformance(@ParameterObject AdminDashboardDateFilter filter) {
        return service.tripPerformance(filter);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardDetail.Alerts alerts() { return service.alerts(); }
}
