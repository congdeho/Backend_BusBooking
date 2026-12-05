package com.example.busbookingmanagement.application.dto.websocket;

import java.util.List;

public class SeatUpdateMessage {
    private Long scheduleId;
    private List<SeatDTO> seats;
    private List<Long> failedSeatIds; // seat ids that failed to book (already booked/missing)
    private String holderId; // identifies the browser/tab that initiated a hold request
    private Long heldSeatId; // positive acknowledgement for this request

    public SeatUpdateMessage() {}

    public SeatUpdateMessage(Long scheduleId, List<SeatDTO> seats) {
        this.scheduleId = scheduleId;
        this.seats = seats;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public List<SeatDTO> getSeats() {
        return seats;
    }

    public void setSeats(List<SeatDTO> seats) {
        this.seats = seats;
    }

    public List<Long> getFailedSeatIds() {
        return failedSeatIds;
    }

    public void setFailedSeatIds(List<Long> failedSeatIds) {
        this.failedSeatIds = failedSeatIds;
    }

    public String getHolderId() {
        return holderId;
    }

    public void setHolderId(String holderId) {
        this.holderId = holderId;
    }

    public Long getHeldSeatId() {
        return heldSeatId;
    }

    public void setHeldSeatId(Long heldSeatId) {
        this.heldSeatId = heldSeatId;
    }
}
