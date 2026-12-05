package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.response.SeatDTO;
import com.example.busbookingmanagement.domain.model.Seat;
import com.example.busbookingmanagement.infrastructure.persistence.repository.SeatRepository;
import com.example.busbookingmanagement.application.service.SeatService;
import com.example.busbookingmanagement.application.service.TripSeatInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SeatServiceImpl implements SeatService {
    private final SeatRepository seatRepository;
    private final TripSeatInventoryService inventoryService;

    @Override
    public List<SeatDTO> getAvailableSeatsBySchedule(Long scheduleId) {
        return inventoryService.list(scheduleId)
                .stream()
                .filter(item -> item.status() == com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.AVAILABLE)
                .map(item -> SeatDTO.builder()
                        .seatId(item.seatId())
                        .seatNumber(item.seatNumber())
                        .status(Seat.Status.AVAILABLE)
                        .build())
                .collect(Collectors.toList());
    }
}
