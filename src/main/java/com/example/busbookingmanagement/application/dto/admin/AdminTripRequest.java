package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;import java.time.LocalDateTime;
public record AdminTripRequest(@NotNull Long routeId,@NotNull Long busId,Long depotId,@Size(max=50)String boardingGate,@NotNull LocalDateTime departureTime,@NotNull LocalDateTime arrivalTime){}
