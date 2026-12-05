package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Promotion;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPromotionRequest(@NotBlank @Size(max=80) String code, @Size(max=255) String description,
        @NotNull Promotion.DiscountType discountType, @NotNull @DecimalMin("0.01") BigDecimal discountValue,
        @DecimalMin("0") BigDecimal minOrderAmount, @Positive Integer totalQuota, @Positive Integer perCustomerQuota,
        LocalDateTime startDate, LocalDateTime endDate, @NotNull Promotion.Status status, Long version) { }
