package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.DriverStore;
import com.example.busbookingmanagement.domain.model.Driver;
import com.example.busbookingmanagement.infrastructure.persistence.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DriverStoreAdapter implements DriverStore {
    private final DriverRepository repository;

    public Optional<Driver> findById(Long id) { return repository.findById(id); }
}
