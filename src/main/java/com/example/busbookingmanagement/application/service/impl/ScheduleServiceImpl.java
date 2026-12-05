package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.response.ScheduleResponse;
import com.example.busbookingmanagement.application.dto.request.ScheduleRequest;
import com.example.busbookingmanagement.domain.model.Schedule;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.Route;
import com.example.busbookingmanagement.application.port.out.ScheduleStore;
import com.example.busbookingmanagement.application.port.out.BusStore;
import com.example.busbookingmanagement.application.port.out.RouteStore;
import com.example.busbookingmanagement.application.service.PriceCalculationService;
import com.example.busbookingmanagement.application.service.ScheduleService;
import com.example.busbookingmanagement.application.dto.pricing.PriceCalculationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleStore scheduleRepository;
    private final BusStore busRepository;
    private final RouteStore routeRepository;
    private final PriceCalculationService priceCalculationService;

    @Override
    public List<ScheduleResponse> getAll() {
        List<Schedule> schedules = scheduleRepository.findAll();
        return schedules.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public Optional<ScheduleResponse> getById(Long id) {
        return scheduleRepository.findById(id).map(this::toResponse);
    }

    @Override
    public List<ScheduleResponse> getByRoute(Long routeId) {
        List<Schedule> schedules = scheduleRepository.findByRouteId(routeId);
        return schedules.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<ScheduleResponse> getByRouteAndDate(Long routeId, LocalDate date) {
        if (routeId == null || date == null) {
            return List.of();
        }
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(LocalTime.MAX);
        List<Schedule> schedules = scheduleRepository.findByRouteIdAndDepartureTimeBetween(routeId, startOfDay, endOfDay);
        return schedules.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public ScheduleResponse create(ScheduleRequest request) {
        return toResponse(scheduleRepository.save(toEntity(request)));
    }

    @Override
    public ScheduleResponse update(Long id, ScheduleRequest request) {
        Schedule existing = scheduleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found"));
        existing.setRoute(findRoute(request.getRouteId()));
        existing.setBus(findBus(request.getBusId()));
        existing.setDepartureTime(request.getDepartureTime());
        existing.setArrivalTime(request.getArrivalTime());
        existing.setAvailableSeats(request.getAvailableSeats());
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        return toResponse(scheduleRepository.save(existing));
    }

    @Override
    public void delete(Long id) {
        scheduleRepository.deleteById(id);
    }

    private Schedule toEntity(ScheduleRequest request) {
        return Schedule.builder()
                .route(findRoute(request.getRouteId()))
                .bus(findBus(request.getBusId()))
                .departureTime(request.getDepartureTime())
                .arrivalTime(request.getArrivalTime())
                .availableSeats(request.getAvailableSeats())
                .status(request.getStatus() != null ? request.getStatus() : Schedule.Status.SCHEDULED)
                .build();
    }

    private Route findRoute(Long routeId) {
        return routeRepository.findById(routeId)
                .orElseThrow(() -> new IllegalArgumentException("Route not found"));
    }

    private Bus findBus(Long busId) {
        return busRepository.findById(busId)
                .orElseThrow(() -> new IllegalArgumentException("Bus not found"));
    }

    private ScheduleResponse toResponse(Schedule s) {
        PriceCalculationResult calc = priceCalculationService.calculatePrice(
                (s.getRoute() != null && s.getRoute().getBasePrice() != null) ? s.getRoute().getBasePrice().intValue() : null,
                null,
                (s.getBus() != null) ? s.getBus().getBusType() : null,
                null
        );

        ScheduleResponse r = ScheduleResponse.builder()
                .scheduleId(s.getScheduleId())
                .routeId(s.getRoute() != null ? s.getRoute().getRouteId() : null)
                .routeCode(s.getRoute() != null ? s.getRoute().getCode() : null)
                .startPoint(s.getRoute() != null ? s.getRoute().getStartPoint() : null)
                .endPoint(s.getRoute() != null ? s.getRoute().getEndPoint() : null)
                .distanceKm(s.getRoute() != null ? s.getRoute().getDistanceKm() : null)
                .estimatedTime(s.getRoute() != null ? s.getRoute().getEstimatedTime() : null)
                .busId(s.getBus() != null ? s.getBus().getBusId() : null)
                .busName(s.getBus() != null
                        ? java.util.stream.Stream.of(s.getBus().getManufacturer(), s.getBus().getModelName())
                                .filter(value -> value != null && !value.isBlank())
                                .collect(java.util.stream.Collectors.joining(" "))
                        : null)
                .busType(s.getBus() != null ? s.getBus().getBusType() : null)
                .licensePlate(s.getBus() != null ? s.getBus().getLicensePlate() : null)
                .totalSeats(s.getBus() != null ? s.getBus().getTotalSeats() : null)
                .departureTime(s.getDepartureTime())
                .arrivalTime(s.getArrivalTime())
                .availableSeats(s.getAvailableSeats())
                .status(s.getStatus() != null ? s.getStatus().name() : null)
                .basePrice(s.getRoute() != null && s.getRoute().getBasePrice() != null ? s.getRoute().getBasePrice().intValue() : null)
                .computedPrice(calc != null ? calc.getComputedPrice() : null)
                .priceBreakdown(calc != null ? calc.getPriceBreakdown() : null)
                .build();
        return r;
    }
}
