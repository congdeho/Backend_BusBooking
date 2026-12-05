package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Booking;import java.time.LocalDateTime;import java.util.List;
public record AdminBookingResponse(Long bookingId,String bookingCode,Long customerId,String customerName,String phone,Long tripId,String route,LocalDateTime departureTime,List<String> seats,Booking.Status status,Booking.SalesChannel salesChannel,Double totalAmount,Double discountAmount,Double finalAmount,String cancellationReason,Long version){}
