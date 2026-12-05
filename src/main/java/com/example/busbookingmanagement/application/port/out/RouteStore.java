package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.Route;

import java.util.Optional;

public interface RouteStore {
    Optional<Route> findById(Long id);
}
