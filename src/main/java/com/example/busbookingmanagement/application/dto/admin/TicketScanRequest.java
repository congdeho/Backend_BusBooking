package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;
public record TicketScanRequest(@NotBlank String qrPayload,@NotNull Action action,@Size(max=100)String deviceId, @Positive Long tripId){public enum Action{CHECK_IN,BOARD,USE}}
