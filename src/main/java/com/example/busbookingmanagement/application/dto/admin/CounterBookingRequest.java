package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;import java.util.List;
public record CounterBookingRequest(@NotNull Long customerId,@NotNull Long tripId,@NotEmpty List<@NotNull Long> seatIds,Long promotionId,Boolean paidCash){}
