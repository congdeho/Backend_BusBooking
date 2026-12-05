package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Depot;

import java.math.BigDecimal;
import java.time.Instant;

public record DepotResponse(
        Long depotId,
        String code,
        String name,
        Depot.Type type,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone,
        Integer capacity,
        Depot.Status status,
        long occupiedSlots,
        Instant createdAt,
        Instant updatedAt,
        Long version
) {
}
