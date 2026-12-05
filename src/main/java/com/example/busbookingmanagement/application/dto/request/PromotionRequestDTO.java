package com.example.busbookingmanagement.application.dto.request;

import com.example.busbookingmanagement.domain.model.Promotion;
import lombok.*;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromotionRequestDTO {
    @NotBlank @Size(max = 80) private String code;
    private String description;
    @NotNull private Promotion.DiscountType discountType;
    @NotNull @DecimalMin(value = "0.01") private BigDecimal discountValue;
    @DecimalMin(value = "0") private BigDecimal minOrderAmount;
    @Positive private Integer totalQuota;
    @Positive private Integer perCustomerQuota;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Promotion.Status status;
}
