package com.example.busbookingmanagement.application.dto.request;

import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusRequest {
    private String licensePlate;
    private String busType;
    private Integer totalSeats;
    private Long driverId;
    private BusStatus status;
}
