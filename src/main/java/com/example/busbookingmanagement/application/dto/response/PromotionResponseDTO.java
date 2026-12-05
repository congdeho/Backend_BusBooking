package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.Promotion;
import lombok.*;

import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromotionResponseDTO {
    private Long promotionId;
    private String code;
    private String description;
    private Promotion.DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal minOrderAmount;
    private Integer totalQuota;
    private Integer perCustomerQuota;
    private Integer usedCount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Promotion.Status status;
    private boolean archived;
    private Long version;
}
