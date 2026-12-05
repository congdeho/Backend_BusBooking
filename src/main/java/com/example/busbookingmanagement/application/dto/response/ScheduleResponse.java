package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.application.dto.pricing.PriceBreakdown;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduleResponse {
    private Long scheduleId;
    private Long routeId;
    private String routeCode;
    private String startPoint;
    private String endPoint;
    private Double distanceKm;
    private String estimatedTime;
    private Long busId;
    private String busName;
    private String busType;
    private String licensePlate;
    private Integer totalSeats;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private Integer availableSeats;
    private String status;

    // pricing
    private Integer basePrice;
    private Integer computedPrice;
    private PriceBreakdown priceBreakdown;
}
