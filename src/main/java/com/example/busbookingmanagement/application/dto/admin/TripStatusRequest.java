package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Schedule;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TripStatusRequest(
        @NotNull Schedule.Status status,
        @Size(max = 255) String reason
) {}
