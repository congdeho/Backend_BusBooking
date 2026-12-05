package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Depot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DepotRequest(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        @NotNull Depot.Type type,
        @NotBlank @Size(max = 255) String address,
        BigDecimal latitude,
        BigDecimal longitude,
        @Size(max = 30) String phone,
        @Min(0) @Max(100000) Integer capacity,
        Depot.Status status
) {
}
