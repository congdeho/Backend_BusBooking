package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;import java.util.List;
public record SeatHoldRequest(@NotEmpty List<@NotNull Long> seatIds,@Min(1)@Max(30)Integer minutes){}
