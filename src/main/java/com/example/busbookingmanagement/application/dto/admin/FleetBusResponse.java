package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import java.time.LocalDate;
import java.util.List;

public record FleetBusResponse(Long busId, String licensePlate, String busType, String manufacturer, String modelName,
                               Integer manufactureYear, Integer totalSeats, Long driverId, String driverName,
                               Long depotId, String depotName, Long odometerKm, LocalDate registrationExpiry,
                               LocalDate inspectionExpiry, LocalDate insuranceExpiry, BusStatus status,
                               List<String> alerts, Long version, List<String> seatNumbers) { }
