package com.example.busbookingmanagement.application.dto.response;

import java.time.OffsetDateTime;

public record VnPayCheckoutResponse(
        Long paymentId,
        Long bookingId,
        String merchantReference,
        String paymentUrl,
        OffsetDateTime expiresAt
) {
}
