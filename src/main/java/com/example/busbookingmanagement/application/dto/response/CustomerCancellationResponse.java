package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.Refund;

import java.math.BigDecimal;
import java.time.Instant;

public record CustomerCancellationResponse(Long id, Refund.Status status, BigDecimal amount,
                                           Instant requestedAt, String rejectionNote) {
    public static CustomerCancellationResponse from(Refund refund) {
        return new CustomerCancellationResponse(refund.getRefundId(), refund.getStatus(), refund.getAmount(),
                refund.getRequestedAt(), refund.getStatus() == Refund.Status.REJECTED ? refund.getDecisionNote() : null);
    }
}
