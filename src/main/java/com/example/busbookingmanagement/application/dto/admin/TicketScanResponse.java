package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Ticket;import java.time.Instant;
public record TicketScanResponse(String ticketCode, Ticket.Status status, String passengerName, String seatNumber,
                                 Long tripId, Instant scannedAt, boolean replayed, TicketTripInfo trip,
                                 boolean alreadyBoarded) {}
