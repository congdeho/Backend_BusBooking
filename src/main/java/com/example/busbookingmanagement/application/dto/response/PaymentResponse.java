package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long paymentId,
        Long bookingId,
        Payment.Method method,
        String merchantReference,
        String transactionId,
        BigDecimal amount,
        LocalDateTime paymentTime,
        Payment.Status status
) {
}
