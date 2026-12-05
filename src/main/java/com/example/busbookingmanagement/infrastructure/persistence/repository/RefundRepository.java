package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Refund;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface RefundRepository extends JpaRepository<Refund, Long>, JpaSpecificationExecutor<Refund> {
    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.payment.paymentId = :paymentId and r.status in (com.example.busbookingmanagement.domain.model.Refund.Status.REQUESTED, com.example.busbookingmanagement.domain.model.Refund.Status.APPROVED, com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED)")
    BigDecimal sumCommittedByPaymentId(@Param("paymentId") Long paymentId);
    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.status = com.example.busbookingmanagement.domain.model.Refund.Status.COMPLETED")
    BigDecimal sumCompletedAmount();
    long countByStatus(Refund.Status status);
}
