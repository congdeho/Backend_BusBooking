package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Ticket;import java.time.*;
public record AdminTicketResponse(Long ticketId,String ticketCode,Long bookingId,String bookingCode,Long tripId,String passengerName,String phone,String seatNumber,Double price,Ticket.Status status,Instant issuedAt,boolean qrAvailable,Long version, TicketTripInfo trip, boolean canRotateQr){}
