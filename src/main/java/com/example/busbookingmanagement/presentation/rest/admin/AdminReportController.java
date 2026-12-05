package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.dto.admin.AdminReportSummary;
import com.example.busbookingmanagement.application.service.AdminReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/v1/reports") @RequiredArgsConstructor
public class AdminReportController {
    private final AdminReportService service;
    @GetMapping("/summary") @PreAuthorize("hasAuthority('report.read') or hasAuthority('report.export') or hasAnyRole('ADMIN','SUPER_ADMIN')") public AdminReportSummary summary(){return service.summary();}
}
