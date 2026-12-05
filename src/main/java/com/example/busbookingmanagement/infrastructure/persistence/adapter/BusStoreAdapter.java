package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.BusStore;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BusStoreAdapter implements BusStore {
    private final BusRepository repository;

    public List<Bus> findAll() { return repository.findAll(); }
    public Optional<Bus> findById(Long id) { return repository.findById(id); }
    public Optional<Bus> findByLicensePlate(String licensePlate) { return repository.findByLicensePlate(licensePlate); }
    public Bus save(Bus bus) { return repository.save(bus); }
    public void deleteById(Long id) { repository.deleteById(id); }
}
