package com.example.busbookingmanagement.presentation.rest;

import com.example.busbookingmanagement.application.dto.request.ScheduleRequest;
import com.example.busbookingmanagement.application.dto.response.ScheduleResponse;
import com.example.busbookingmanagement.application.service.ScheduleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
@Tag(name = "Schedule API", description = "Quản lý lịch trình")
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    public List<ScheduleResponse> getAll(
            @RequestParam(value = "routeId", required = false) Long routeId,
            @RequestParam(value = "date", required = false) String dateStr
    ) {
        if (routeId != null && dateStr != null) {
            try {
                LocalDate date = LocalDate.parse(dateStr);
                return scheduleService.getByRouteAndDate(routeId, date);
            } catch (DateTimeParseException ex) {
                // invalid date format -> return empty list (frontend should validate)
                return List.of();
            }
        } else if (routeId != null) {
            return scheduleService.getByRoute(routeId);
        }
        return scheduleService.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> getById(@PathVariable Long id) {
        return scheduleService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ScheduleResponse create(@RequestBody ScheduleRequest request) {
        return scheduleService.create(request);
    }

    @PutMapping("/{id}")
    public ScheduleResponse update(@PathVariable Long id, @RequestBody ScheduleRequest request) {
        return scheduleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        scheduleService.delete(id);
    }
}
