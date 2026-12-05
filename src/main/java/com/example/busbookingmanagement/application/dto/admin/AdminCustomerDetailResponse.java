package com.example.busbookingmanagement.application.dto.admin;
import java.time.*;
import java.util.List;
public record AdminCustomerDetailResponse(AdminCustomerSummaryResponse customer, LocalDate dateOfBirth, String gender,
        String address, String blacklistReason, LocalDate blacklistedUntil, List<Note> notes, List<Tag> tags,
        List<Consent> consents, List<BookingActivity> bookings, List<TicketActivity> tickets, List<PaymentActivity> payments) {
    public record Note(Long id, String content, Long createdByUserId, Instant createdAt) {}
    public record Tag(Long id, String code, String name, String color) {}
    public record Consent(String type, boolean granted, String source, String policyVersion, Instant capturedAt) {}
    public record BookingActivity(Long id, String code, String status, Long tripId, LocalDateTime departureTime, double amount, LocalDateTime bookedAt) {}
    public record TicketActivity(Long id, String code, String status, double price, Instant issuedAt) {}
    public record PaymentActivity(Long id, String method, String status, double amount, LocalDateTime paidAt, String transactionId) {}
}
