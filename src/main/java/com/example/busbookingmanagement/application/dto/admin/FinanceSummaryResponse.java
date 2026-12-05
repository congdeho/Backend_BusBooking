package com.example.busbookingmanagement.application.dto.admin;

import java.math.BigDecimal;

public record FinanceSummaryResponse(BigDecimal successfulRevenue, BigDecimal completedRefunds,
        BigDecimal netRevenue, long successfulPayments, long pendingRefunds) { }
