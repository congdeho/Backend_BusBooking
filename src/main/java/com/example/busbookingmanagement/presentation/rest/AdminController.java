package com.example.busbookingmanagement.presentation.rest;

import com.example.busbookingmanagement.application.dto.response.AdminOverviewResponse;
import com.example.busbookingmanagement.application.service.AdminOverviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminOverviewService adminOverviewService;

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> overview() {
        return ResponseEntity.ok(adminOverviewService.getOverview());
    }
}
