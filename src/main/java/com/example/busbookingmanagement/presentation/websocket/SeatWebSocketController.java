package com.example.busbookingmanagement.presentation.websocket;

import com.example.busbookingmanagement.application.dto.websocket.BookedSeatsMessage;
import com.example.busbookingmanagement.application.dto.websocket.HoldSeatMessage;
import com.example.busbookingmanagement.application.dto.websocket.SeatUpdateMessage;
import com.example.busbookingmanagement.application.service.impl.SeatWebSocketServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class SeatWebSocketController {
    private final SimpMessagingTemplate messaging;
    private final SeatWebSocketServiceImpl seats;

    @MessageMapping("/hold-seat")
    public void holdSeat(HoldSeatMessage message, @Header("simpSessionId") String sessionId) {
        if (!validSeat(message)) return;
        SeatUpdateMessage update = seats.holdSeat(message.getScheduleId(), message.getSeatId(), sessionId);
        update.setHolderId(message.getHolderId());
        publish(new SeatUpdateMessage(update.getScheduleId(), update.getSeats()));
        var headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headers.setSessionId(sessionId);
        headers.setLeaveMutable(true);
        messaging.convertAndSendToUser(sessionId, "/queue/seat-holds", update, headers.getMessageHeaders());
    }

    @MessageMapping("/release-seat")
    public void releaseSeat(HoldSeatMessage message, @Header("simpSessionId") String sessionId) {
        if (!validSeat(message)) return;
        publish(seats.releaseHold(message.getScheduleId(), message.getSeatId(), sessionId));
    }

    @MessageMapping({"/seat-snapshot", "/booked-seats"})
    public void snapshot(BookedSeatsMessage message) {
        // Legacy clients can still request a snapshot, but only checkout changes persisted seat status.
        if (message.getScheduleId() != null && message.getScheduleId() > 0) {
            publish(seats.getSeatsForSchedule(message.getScheduleId()));
        }
    }

    private boolean validSeat(HoldSeatMessage message) {
        return message.getScheduleId() != null && message.getScheduleId() > 0
                && message.getSeatId() != null && message.getSeatId() > 0;
    }

    private void publish(SeatUpdateMessage update) {
        messaging.convertAndSend("/topic/seats/" + update.getScheduleId(), update);
    }
}
