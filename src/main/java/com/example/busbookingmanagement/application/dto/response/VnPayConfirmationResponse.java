package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.Payment;

public record VnPayConfirmationResponse(
        boolean success,
        Long paymentId,
        Long bookingId,
        Long invoiceId,
        String message,
        Payment.Status status
) {
}
