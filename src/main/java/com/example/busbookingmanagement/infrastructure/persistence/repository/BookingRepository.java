package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {
    List<Booking> findByUserUserId(Long userId);
    java.util.Optional<Booking> findByBookingCode(String bookingCode);
    @Query("select b.user.userId, count(b), max(b.bookingDate) from Booking b where b.user.userId in :userIds group by b.user.userId")
    List<Object[]> summarizeByUserIds(@Param("userIds") Collection<Long> userIds);
    boolean existsByPromotionPromotionId(Long promotionId);
    @Query("select b.user.userId, count(b), max(b.bookingDate) from Booking b where b.user.userId in :userIds and b.schedule.depot.depotId in :depotIds group by b.user.userId")
    List<Object[]> summarizeByUserAndDepotIds(@Param("userIds") Collection<Long> userIds, @Param("depotIds") Collection<Long> depotIds);

    long countByBookingDateGreaterThanEqualAndBookingDateLessThan(LocalDateTime from, LocalDateTime until);

    long countByStatus(Booking.Status status);
    long countByScheduleScheduleIdAndStatusIn(Long tripId, Collection<Booking.Status> statuses);
    @Query("select b.status, coalesce(sum(b.finalAmount), 0), count(b) from Booking b group by b.status")
    List<Object[]> summarizeByStatus();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b join fetch b.user where b.bookingId = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);
}
