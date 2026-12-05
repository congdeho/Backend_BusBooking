package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.ParkingSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {
    List<ParkingSlot> findByDepotDepotIdOrderBySlotCode(Long depotId);
    long countByDepotDepotIdAndStatus(Long depotId, ParkingSlot.Status status);
}
