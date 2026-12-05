package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.ParkingSlot;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParkingSlotRequest(
        @NotBlank @Size(max = 30) String slotCode,
        Long currentBusId,
        ParkingSlot.Status status
) {
}
