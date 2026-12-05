package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.User;
import java.time.LocalDateTime;
public record AdminCustomerSummaryResponse(Long customerId, String fullName, String email, String phone,
        User.Status status, boolean blacklisted, long bookingCount, double totalSpent, LocalDateTime lastBookingAt, Long version) {}
