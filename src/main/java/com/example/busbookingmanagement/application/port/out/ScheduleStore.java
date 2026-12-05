package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.Schedule;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ScheduleStore {
    List<Schedule> findAll();
    Optional<Schedule> findById(Long id);
    List<Schedule> findByRouteId(Long routeId);
    List<Schedule> findByRouteIdAndDepartureTimeBetween(Long routeId, LocalDateTime start, LocalDateTime end);
    Schedule save(Schedule schedule);
    void deleteById(Long id);
}
