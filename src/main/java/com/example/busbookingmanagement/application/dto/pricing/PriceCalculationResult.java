package com.example.busbookingmanagement.application.dto.pricing;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceCalculationResult {
    private int computedPrice;
    private PriceBreakdown priceBreakdown;
}
