package com.example.busbookingmanagement.application.dto.websocket;

public class HoldSeatMessage {
    private Long scheduleId;
    private Long seatId;
    private String holderId; // optional: client session id or user id

    public HoldSeatMessage() {}

    public HoldSeatMessage(Long scheduleId, Long seatId) {
        this.scheduleId = scheduleId;
        this.seatId = seatId;
    }

    public HoldSeatMessage(Long scheduleId, Long seatId, String holderId) {
        this.scheduleId = scheduleId;
        this.seatId = seatId;
        this.holderId = holderId;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public Long getSeatId() {
        return seatId;
    }

    public void setSeatId(Long seatId) {
        this.seatId = seatId;
    }

    public String getHolderId() {
        return holderId;
    }

    public void setHolderId(String holderId) {
        this.holderId = holderId;
    }
}
