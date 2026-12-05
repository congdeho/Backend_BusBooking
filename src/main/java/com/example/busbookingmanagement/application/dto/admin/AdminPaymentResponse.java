package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentResponse(Long id, Long bookingId, String bookingCode, Long customerId, String customerName,
        Payment.Method method, String transactionId, BigDecimal amount, BigDecimal refundableAmount,
        LocalDateTime paymentTime, Payment.Status status) { }
