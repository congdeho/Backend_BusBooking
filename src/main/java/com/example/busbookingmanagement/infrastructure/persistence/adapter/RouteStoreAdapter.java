package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.RouteStore;
import com.example.busbookingmanagement.domain.model.Route;
import com.example.busbookingmanagement.infrastructure.persistence.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RouteStoreAdapter implements RouteStore {
    private final RouteRepository repository;

    public Optional<Route> findById(Long id) { return repository.findById(id); }
}
