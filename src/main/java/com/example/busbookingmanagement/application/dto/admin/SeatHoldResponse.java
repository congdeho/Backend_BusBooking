package com.example.busbookingmanagement.application.dto.admin;
import java.time.Instant;import java.util.List;
public record SeatHoldResponse(String holdToken,Instant expiresAt,List<TripSeatInventoryResponse> seats){}
