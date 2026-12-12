package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Refund;
import java.math.BigDecimal;
import java.time.Instant;

public record AdminRefundResponse(Long id, Long paymentId, String bookingCode, BigDecimal amount, String reason,
        Refund.Status status, Long requestedByUserId, Long decidedByUserId, String decisionNote,
        Instant requestedAt, Instant decidedAt, Instant completedAt, Long version,
        boolean bookingCancellation, String transactionId, String merchantReference) { }
