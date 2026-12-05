package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.Driver;

import java.util.Optional;

public interface DriverStore {
    Optional<Driver> findById(Long id);
}
