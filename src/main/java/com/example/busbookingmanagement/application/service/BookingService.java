package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.BookingResponse;
import com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse;
import com.example.busbookingmanagement.application.dto.request.BookingRequest;
import com.example.busbookingmanagement.domain.model.Booking;

import java.util.List;

public interface BookingService {
    List<BookingResponse> getAll();
    BookingResponse getById(Long id);
    BookingResponse create(BookingRequest request);
    BookingResponse update(Long id, BookingRequest request);
    void delete(Long id);
    List<BookingResponse> getByUserId(Long userId);
    void selectSeats(Long bookingId, List<Long> seatIds);
    void cancelSeat(Long bookingId, Long seatId);

    // create a PENDING booking and persist chosen seat ids (BookingSeat entries)
    BookingResponse createPendingBookingWithSeats(Booking booking, List<Long> seatIds);

    // return full booking details (booking, seats, tickets, payment, invoice)
    BookingDetailsResponse getBookingDetails(Long bookingId);
}
