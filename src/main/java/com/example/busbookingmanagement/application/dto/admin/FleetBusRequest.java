package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record FleetBusRequest(
        @NotBlank @Size(max = 30) String licensePlate,
        @NotBlank @Size(max = 100) String busType,
        @Size(max = 100) String manufacturer,
        @Size(max = 100) String modelName,
        @Min(1950) @Max(2100) Integer manufactureYear,
        @NotNull @Min(1) @Max(200) Integer totalSeats,
        Long driverId,
        Long depotId,
        @Min(0) Long odometerKm,
        LocalDate registrationExpiry,
        LocalDate inspectionExpiry,
        LocalDate insuranceExpiry,
        @NotNull BusStatus status
) { }
