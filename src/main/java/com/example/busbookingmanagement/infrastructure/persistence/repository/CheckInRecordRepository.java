package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.CheckInRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CheckInRecordRepository extends JpaRepository<CheckInRecord, Long> {
    Optional<CheckInRecord> findByIdempotencyKey(String key);

    Optional<CheckInRecord> findFirstByTicketTicketIdAndActionOrderByScannedAtAsc(Long ticketId, String action);

    List<CheckInRecord> findByTicketBookingBookingIdAndActionOrderByScannedAtAsc(Long bookingId, String action);
}
