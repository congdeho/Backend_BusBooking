package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record DriverLeaveRequest(@NotNull Long driverId, @NotNull LocalDate fromDate, @NotNull LocalDate toDate,
                                 @NotBlank @Size(max=255) String reason) {}
