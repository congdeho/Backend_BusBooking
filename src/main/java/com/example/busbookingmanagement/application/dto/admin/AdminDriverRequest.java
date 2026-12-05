package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Driver;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record AdminDriverRequest(
        @NotBlank @Size(max=150) String fullName,
        @Size(max=30) String phone,
        @Email @Size(max=190) String email,
        @NotBlank @Size(max=80) String licenseNumber,
        @NotBlank @Size(max=20) String licenseClass,
        @NotNull LocalDate licenseExpiry,
        Long primaryDepotId,
        @NotNull Driver.Status status
) {}
