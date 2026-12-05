package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.ScheduleResponse;
import com.example.busbookingmanagement.application.dto.request.ScheduleRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ScheduleService {
    List<ScheduleResponse> getAll();
    Optional<ScheduleResponse> getById(Long id);
    List<ScheduleResponse> getByRoute(Long routeId);
    // Get schedules for a route on a specific date
    List<ScheduleResponse> getByRouteAndDate(Long routeId, LocalDate date);
    ScheduleResponse create(ScheduleRequest request);
    ScheduleResponse update(Long id, ScheduleRequest request);
    void delete(Long id);
}
