package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long>, JpaSpecificationExecutor<Route> {

    // Find routes by start and end points (case-insensitive, partial match)
    List<Route> findByStartPointContainingIgnoreCaseAndEndPointContainingIgnoreCase(String startPoint, String endPoint);
    java.util.Optional<Route> findByCode(String code);
}
