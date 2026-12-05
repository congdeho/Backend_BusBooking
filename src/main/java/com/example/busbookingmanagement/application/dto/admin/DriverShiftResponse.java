package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.DriverShift;
import java.time.Instant;

public record DriverShiftResponse(Long driverShiftId, Long driverId, String driverName, Long depotId, String depotName,
                                  Instant startsAt, Instant endsAt, DriverShift.Status status, String note, Long version) {}
