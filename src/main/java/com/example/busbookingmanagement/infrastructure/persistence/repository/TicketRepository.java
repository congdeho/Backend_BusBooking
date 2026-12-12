package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {
    long countByIssuedAtGreaterThanEqualAndIssuedAtLessThan(Instant from, Instant until);

    List<Ticket> findByBookingBookingId(Long bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.booking.bookingId = :bookingId order by t.ticketId")
    List<Ticket> findByBookingForUpdate(@Param("bookingId") Long bookingId);
    List<Ticket> findByTicketCodeStartingWithAndStatusAndQrPayloadIsNull(String prefix, Ticket.Status status);
    java.util.Optional<Ticket> findByTicketCode(String code);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select t from Ticket t where t.ticketCode=:code") java.util.Optional<Ticket> findByTicketCodeForUpdate(@Param("code")String code);

    @Query("select t.booking.schedule.scheduleId from Ticket t where t.ticketCode = :code")
    java.util.Optional<Long> findTripIdByTicketCode(@Param("code") String code);

    @Query("select t.booking.schedule.scheduleId from Ticket t where t.ticketId = :ticketId")
    java.util.Optional<Long> findTripIdByTicketId(@Param("ticketId") Long ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.ticketId = :ticketId")
    java.util.Optional<Ticket> findByIdForUpdate(@Param("ticketId") Long ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from Ticket t
            where t.status = :status and t.booking.bookingId in (
                select b.bookingId from Booking b where b.schedule.scheduleId = :tripId
            )
            order by t.ticketId
            """)
    List<Ticket> findByTripAndStatusForUpdate(@Param("tripId") Long tripId, @Param("status") Ticket.Status status);

    @Query("select t from Ticket t join fetch t.booking b join fetch b.user join fetch b.schedule s join fetch s.route join fetch t.seat where s.scheduleId=:tripId") List<Ticket> findManifestByTripId(@Param("tripId")Long tripId);
    List<Ticket> findByBookingUserUserIdOrderByIssuedAtDesc(Long userId);
    boolean existsByBookingScheduleScheduleIdAndStatusIn(Long tripId, List<Ticket.Status> statuses);
    boolean existsByBookingBookingIdAndStatusIn(Long bookingId, List<Ticket.Status> statuses);
}
