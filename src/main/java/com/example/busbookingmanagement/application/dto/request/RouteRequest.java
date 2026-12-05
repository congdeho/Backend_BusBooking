package com.example.busbookingmanagement.application.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteRequest {
    private String startPoint;
    private String endPoint;
    private Double distanceKm;
    private Double basePrice;
    private String estimatedTime;
}
