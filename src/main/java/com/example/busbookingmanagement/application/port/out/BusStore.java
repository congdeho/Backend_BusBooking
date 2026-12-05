package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.Bus;

import java.util.List;
import java.util.Optional;

public interface BusStore {
    List<Bus> findAll();
    Optional<Bus> findById(Long id);
    Optional<Bus> findByLicensePlate(String licensePlate);
    Bus save(Bus bus);
    void deleteById(Long id);
}
