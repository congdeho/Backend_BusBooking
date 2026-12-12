package com.example.busbookingmanagement.application.dto.admin;

import java.time.LocalDateTime;

public record TicketTripInfo(Long tripId, String routeName, String licensePlate,
                             LocalDateTime departureTime, String boardingGate) {}
