package com.example.busbookingmanagement.application.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteResponse {
    private Long routeId;
    private String startPoint;
    private String endPoint;
    private Double distanceKm;
    private Double basePrice;
    private Double originalPrice;
    private String estimatedTime;
}
