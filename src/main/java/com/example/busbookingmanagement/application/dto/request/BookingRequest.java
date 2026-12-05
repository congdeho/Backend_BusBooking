package com.example.busbookingmanagement.application.dto.request;

import com.example.busbookingmanagement.domain.model.Booking;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingRequest {
    private Long userId;
    private Long scheduleId;
    private Long promotionId;
    private LocalDateTime bookingDate;
    private Booking.Status status;
    private Double totalAmount;
    private Double discountAmount;
    private Double finalAmount;
    private List<Long> seatIds;
}
