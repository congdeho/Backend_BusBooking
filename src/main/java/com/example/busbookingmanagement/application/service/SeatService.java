package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.SeatDTO;
import java.util.List;

public interface SeatService {
    List<SeatDTO> getAvailableSeatsBySchedule(Long scheduleId);
}
