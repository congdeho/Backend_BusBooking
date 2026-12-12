package com.example.busbookingmanagement.application.dto.admin;

public record TripCancellationImpact(Long tripId, long activeBookings, long unsettledPayments, boolean boardedPassengers, boolean cancellableStatus) {}
