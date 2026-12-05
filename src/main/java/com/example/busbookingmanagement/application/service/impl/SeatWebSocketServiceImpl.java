package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.websocket.SeatDTO;
import com.example.busbookingmanagement.application.dto.websocket.SeatUpdateMessage;
import com.example.busbookingmanagement.domain.model.Seat;
import com.example.busbookingmanagement.domain.model.TripSeatInventory;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TripSeatInventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
public class SeatWebSocketServiceImpl {
    private static final Duration HOLD_TIMEOUT = Duration.ofMinutes(5);

    private final TripSeatInventoryRepository inventory;
    private final SimpMessagingTemplate messaging;
    private final ConcurrentMap<SeatKey, Hold> holds = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public SeatUpdateMessage getSeatsForSchedule(Long scheduleId) {
        return snapshot(scheduleId, inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(scheduleId));
    }

    @Transactional(readOnly = true)
    public SeatUpdateMessage holdSeat(Long scheduleId, Long seatId, String sessionId) {
        var rows = inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(scheduleId);
        Instant now = Instant.now();
        boolean available = rows.stream().anyMatch(row -> seatId.equals(row.getSeat().getSeatId())
                && TripSeatInventory.Status.AVAILABLE.name().equals(persistedStatus(row, now)));
        Hold result = available ? holds.compute(new SeatKey(scheduleId, seatId), (key, existing) ->
                existing == null || existing.expired(now) || existing.sessionId().equals(sessionId)
                        ? new Hold(sessionId, now.plus(HOLD_TIMEOUT)) : existing) : null;
        SeatUpdateMessage update = snapshot(scheduleId, rows);
        if (result == null || !result.sessionId().equals(sessionId)) {
            update.setFailedSeatIds(List.of(seatId));
        } else {
            update.setHeldSeatId(seatId);
        }
        return update;
    }

    @Transactional(readOnly = true)
    public SeatUpdateMessage releaseHold(Long scheduleId, Long seatId, String sessionId) {
        holds.computeIfPresent(new SeatKey(scheduleId, seatId), (key, hold) ->
                hold.sessionId().equals(sessionId) ? null : hold);
        return getSeatsForSchedule(scheduleId);
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional(readOnly = true)
    public void sweepExpiredHolds() {
        removeHolds(hold -> hold.expired(Instant.now()));
    }

    @EventListener
    @Transactional(readOnly = true)
    public void releaseDisconnectedSession(SessionDisconnectEvent event) {
        removeHolds(hold -> hold.sessionId().equals(event.getSessionId()));
    }

    private void removeHolds(java.util.function.Predicate<Hold> remove) {
        Set<Long> affected = new HashSet<>();
        holds.forEach((key, hold) -> {
            if (remove.test(hold) && holds.remove(key, hold)) affected.add(key.scheduleId());
        });
        for (Long scheduleId : affected) {
            messaging.convertAndSend("/topic/seats/" + scheduleId, getSeatsForSchedule(scheduleId));
        }
    }

    private SeatUpdateMessage snapshot(Long scheduleId, List<TripSeatInventory> rows) {
        Instant now = Instant.now();
        List<SeatDTO> seats = rows.stream().map(row -> {
            Seat seat = row.getSeat();
            String status = persistedStatus(row, now);
            Hold hold = holds.get(new SeatKey(scheduleId, seat.getSeatId()));
            if (status.equals("AVAILABLE") && hold != null && !hold.expired(now)) status = "HELD";
            return new SeatDTO(seat.getSeatId(), seat.getSeatNumber(), status);
        }).toList();
        return new SeatUpdateMessage(scheduleId, seats);
    }

    private String persistedStatus(TripSeatInventory row, Instant now) {
        Seat.Status physical = row.getSeat().getStatus();
        if (physical == Seat.Status.MAINTENANCE || physical == Seat.Status.RETIRED) return "BLOCKED";
        if (row.getStatus() == TripSeatInventory.Status.HELD && row.getHoldExpiresAt() != null
                && !row.getHoldExpiresAt().isAfter(now)) return "AVAILABLE";
        return row.getStatus().name();
    }

    private record SeatKey(Long scheduleId, Long seatId) {}
    private record Hold(String sessionId, Instant expiresAt) {
        boolean expired(Instant now) { return !expiresAt.isAfter(now); }
    }
}
