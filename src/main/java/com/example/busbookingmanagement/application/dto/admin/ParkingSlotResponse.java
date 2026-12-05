package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.ParkingSlot;

public record ParkingSlotResponse(
        Long parkingSlotId,
        Long depotId,
        String slotCode,
        Long currentBusId,
        String licensePlate,
        ParkingSlot.Status status,
        Long version
) {
}
