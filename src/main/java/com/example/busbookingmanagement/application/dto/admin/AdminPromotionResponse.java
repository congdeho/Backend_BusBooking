package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Promotion;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPromotionResponse(Long id, String code, String description, Promotion.DiscountType discountType,
        BigDecimal discountValue, BigDecimal minOrderAmount, Integer totalQuota, Integer perCustomerQuota,
        Integer usedCount, LocalDateTime startDate, LocalDateTime endDate, Promotion.Status status,
        boolean archived, Long version) { }
