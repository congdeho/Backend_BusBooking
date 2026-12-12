package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingCancellationRequest(@NotBlank @Size(max = 255) String reason) {}
