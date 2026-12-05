package com.example.busbookingmanagement.application.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    private Long bookingId;
    private String bookingCode;
    private String userName;
    private String route;
    private LocalDateTime bookingDate;
    private LocalDateTime departureTime;
    private Double finalAmount;
    private String status;
}
