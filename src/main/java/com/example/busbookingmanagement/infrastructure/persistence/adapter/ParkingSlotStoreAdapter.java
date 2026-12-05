package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.ParkingSlotStore;
import com.example.busbookingmanagement.domain.model.ParkingSlot;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ParkingSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ParkingSlotStoreAdapter implements ParkingSlotStore {
    private final ParkingSlotRepository repository;
    public List<ParkingSlot> findByDepotId(Long depotId) { return repository.findByDepotDepotIdOrderBySlotCode(depotId); }
    public Optional<ParkingSlot> findById(Long id) { return repository.findById(id); }
    public ParkingSlot save(ParkingSlot slot) { return repository.save(slot); }
}
