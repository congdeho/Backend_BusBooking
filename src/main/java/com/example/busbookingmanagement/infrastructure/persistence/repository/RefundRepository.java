package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Refund;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long>, JpaSpecificationExecutor<Refund> {
    Optional<Refund> findFirstByPaymentBookingBookingIdAndBookingCancellationTrueOrderByRefundIdDesc(Long bookingId);

    boolean existsByPaymentBookingBookingIdAndBookingCancellationTrueAndStatus(Long bookingId, Refund.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Refund r where r.refundId = :id")
    Optional<Refund> findByIdForUpdate(@Param("id") Long id);

    @Query("select r.payment.booking.bookingId from Refund r where r.refundId = :id and r.bookingCancellation = true")
    Optional<Long> findCancellationBookingId(@Param("id") Long id);

    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.payment.paymentId = :paymentId and r.status in (com.example.busbookingmanagement.domain.model.Refund.Status.REQUESTED, com.example.busbookingmanagement.domain.model.Refund.Status.APPROVED, com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED)")
    BigDecimal sumCommittedByPaymentId(@Param("paymentId") Long paymentId);
    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.status = com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED")
    BigDecimal sumCompletedAmount();
    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.payment.paymentId = :paymentId and r.status = com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED")
    BigDecimal sumCompletedByPaymentId(@Param("paymentId") Long paymentId);

    long countByStatus(Refund.Status status);
}
