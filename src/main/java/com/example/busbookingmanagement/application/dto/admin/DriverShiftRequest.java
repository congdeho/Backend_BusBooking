package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record DriverShiftRequest(@NotNull Long driverId, Long depotId, @NotNull Instant startsAt,
                                 @NotNull Instant endsAt, @Size(max=255) String note) {}
