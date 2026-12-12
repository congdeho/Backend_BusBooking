package com.example.busbookingmanagement.presentation.rest;

import com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse;
import com.example.busbookingmanagement.application.dto.response.BookingResponse;
import com.example.busbookingmanagement.application.dto.request.BookingRequest;
import com.example.busbookingmanagement.application.dto.admin.BookingCancellationRequest;
import com.example.busbookingmanagement.application.dto.response.CustomerCancellationResponse;
import com.example.busbookingmanagement.application.service.BookingService;
import com.example.busbookingmanagement.application.service.CustomerBookingCancellationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final CustomerBookingCancellationService cancellation;

    @GetMapping
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getById(id));
    }

    // GET /api/bookings/user/{userId} - get all bookings for a user
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingResponse>> getBookingsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(bookingService.getByUserId(userId));
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<BookingDetailsResponse> getBookingDetails(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBookingDetails(id));
    }

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@RequestBody BookingRequest request) {
        return ResponseEntity.ok(bookingService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookingResponse> updateBooking(
            @PathVariable Long id,
            @RequestBody BookingRequest request) {
        return ResponseEntity.ok(bookingService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Abandon an unpaid booking before payment checkout starts")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancellation-request")
    @Operation(summary = "Request cancellation and refund for a VNPay booking owned by the customer")
    public CustomerCancellationResponse requestCancellation(@PathVariable Long id,
                                                             @Valid @RequestBody BookingCancellationRequest request) {
        return cancellation.request(id, request.reason());
    }
}
