package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.ParkingSlot;

import java.util.List;
import java.util.Optional;

public interface ParkingSlotStore {
    List<ParkingSlot> findByDepotId(Long depotId);
    Optional<ParkingSlot> findById(Long id);
    ParkingSlot save(ParkingSlot slot);
}
