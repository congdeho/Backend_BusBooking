package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.ScheduleStore;
import com.example.busbookingmanagement.domain.model.Schedule;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ScheduleStoreAdapter implements ScheduleStore {
    private final ScheduleRepository repository;

    public List<Schedule> findAll() { return repository.findAll(); }
    public Optional<Schedule> findById(Long id) { return repository.findById(id); }
    public List<Schedule> findByRouteId(Long routeId) { return repository.findByRoute_RouteId(routeId); }
    public List<Schedule> findByRouteIdAndDepartureTimeBetween(Long routeId, LocalDateTime start, LocalDateTime end) {
        return repository.findByRoute_RouteIdAndDepartureTimeBetween(routeId, start, end);
    }
    public Schedule save(Schedule schedule) { return repository.save(schedule); }
    public void deleteById(Long id) { repository.deleteById(id); }
}
