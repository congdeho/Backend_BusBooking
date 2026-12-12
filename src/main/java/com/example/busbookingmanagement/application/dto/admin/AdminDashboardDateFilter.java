package com.example.busbookingmanagement.application.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

public record AdminDashboardDateFilter(
        @Schema(type = "string", format = "date", description = "Ngày bắt đầu, bao gồm ngày này") String fromDate,
        @Schema(type = "string", format = "date", description = "Ngày kết thúc, bao gồm ngày này") String toDate
) { }
