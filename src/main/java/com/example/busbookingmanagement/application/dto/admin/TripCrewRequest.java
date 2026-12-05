package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.TripCrewAssignment;import jakarta.validation.constraints.NotNull;
public record TripCrewRequest(@NotNull Long driverId,@NotNull TripCrewAssignment.Role role){}
