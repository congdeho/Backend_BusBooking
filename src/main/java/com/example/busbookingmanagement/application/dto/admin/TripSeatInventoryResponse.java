package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.TripSeatInventory;import java.math.BigDecimal;import java.time.Instant;
public record TripSeatInventoryResponse(Long inventoryId,Long tripId,Long seatId,String seatNumber,TripSeatInventory.Status status,BigDecimal priceSnapshot,Long bookingId,Instant holdExpiresAt,Long version){}
