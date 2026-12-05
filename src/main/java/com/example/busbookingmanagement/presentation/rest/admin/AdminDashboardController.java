package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.dto.admin.AdminDashboardSummary;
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
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardSummary summary() { return service.summary(); }

    @GetMapping("/revenue")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<AdminDashboardDetail.RevenuePoint> revenue(@RequestParam(defaultValue = "14") int days) {
        return service.revenue(days);
    }

    @GetMapping("/occupancy")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardDetail.Occupancy occupancy() { return service.occupancy(); }

    @GetMapping("/trip-performance")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<AdminDashboardDetail.TripPerformance> tripPerformance() { return service.tripPerformance(); }

    @GetMapping("/alerts")
    @PreAuthorize("hasAuthority('dashboard.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminDashboardDetail.Alerts alerts() { return service.alerts(); }
}
