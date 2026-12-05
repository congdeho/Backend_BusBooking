package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.Seat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatDTO {
    private Long seatId;
    private String seatNumber;
    private Seat.Status status;
}
