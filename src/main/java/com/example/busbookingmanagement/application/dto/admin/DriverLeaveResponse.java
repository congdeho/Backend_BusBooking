package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.DriverLeave;
import java.time.LocalDate;

public record DriverLeaveResponse(Long driverLeaveId, Long driverId, String driverName, LocalDate fromDate,
                                  LocalDate toDate, String reason, DriverLeave.Status status, Long version) {}
