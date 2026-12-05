package com.example.busbookingmanagement.application.dto.request;

import com.example.busbookingmanagement.domain.model.Payment;
import jakarta.validation.constraints.NotNull;

public record PaymentCreateRequest(
        @NotNull Long bookingId,
        @NotNull Payment.Method method
) {
}
