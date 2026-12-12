package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {
    Optional<Payment> findFirstByBookingBookingIdOrderByPaymentIdDesc(Long bookingId);

    Optional<Payment> findFirstByBookingBookingIdAndMethodAndStatusOrderByPaymentIdDesc(
            Long bookingId, Payment.Method method, Payment.Status status);

    Optional<Payment> findByMerchantReference(String merchantReference);

    boolean existsByBookingBookingIdAndStatusAndMerchantReferenceIsNotNull(Long bookingId, Payment.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p join fetch p.booking b join fetch b.user where p.merchantReference = :merchantReference")
    Optional<Payment> findByMerchantReferenceForUpdate(@Param("merchantReference") String merchantReference);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS")
    BigDecimal sumSuccessfulAmount();

    @Query("""
            select count(p) from Payment p where p.booking.schedule.scheduleId = :tripId
            and p.booking.status not in (com.example.busbookingmanagement.domain.model.Booking.Status.PENDING,
                                        com.example.busbookingmanagement.domain.model.Booking.Status.CONFIRMED)
            and ((p.status = com.example.busbookingmanagement.domain.model.Payment.Status.PENDING and p.merchantReference is not null)
                or (p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS and p.amount >
                    (select coalesce(sum(r.amount), 0) from Refund r where r.payment = p
                      and r.status = com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED)))
            """)
    long countUnsettledPaymentsOnClosedBookings(@Param("tripId") Long tripId);

    @Query("select p.booking.user.userId, coalesce(sum(p.amount), 0) from Payment p where p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS and p.booking.user.userId in :userIds group by p.booking.user.userId")
    List<Object[]> summarizeSuccessfulByUserIds(@Param("userIds") Collection<Long> userIds);

    @Query("select p.booking.user.userId, coalesce(sum(p.amount), 0) from Payment p where p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS and p.booking.user.userId in :userIds and p.booking.schedule.depot.depotId in :depotIds group by p.booking.user.userId")
    List<Object[]> summarizeSuccessfulByUserAndDepotIds(@Param("userIds") Collection<Long> userIds, @Param("depotIds") Collection<Long> depotIds);

    List<Payment> findByBookingBookingIdAndStatus(Long bookingId, Payment.Status status);

    List<Payment> findByBookingUserUserIdOrderByPaymentTimeDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p join fetch p.booking b join fetch b.user where p.paymentId = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    long countByStatus(Payment.Status status);

    @Query("select p.method, coalesce(sum(p.amount), 0), count(p) from Payment p where p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS group by p.method")
    List<Object[]> summarizeSuccessfulByMethod();

    // VNPay callbacks store paymentTime in UTC. Counter payments store local time.
    String REPORT_PAYMENT_TIME = """
            case when p.method = com.example.busbookingmanagement.domain.model.Payment.Method.VNPAY
                 then timestampadd(hour, 7, p.paymentTime) else p.paymentTime end
            """;

    // Use the same bound midnight for the filter and buckets so grouping follows the JDBC time mapping.
    String REPORT_DAY_INDEX = "timestampdiff(day, :from, (" + REPORT_PAYMENT_TIME + "))";

    @Query("select " + REPORT_DAY_INDEX + ", coalesce(sum(p.amount), 0), count(p) from Payment p " +
            "where p.status = com.example.busbookingmanagement.domain.model.Payment.Status.SUCCESS " +
            "and (" + REPORT_PAYMENT_TIME + ") >= :from and (" + REPORT_PAYMENT_TIME + ") < :to " +
            "group by " + REPORT_DAY_INDEX)
    List<Object[]> revenueByDay(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
