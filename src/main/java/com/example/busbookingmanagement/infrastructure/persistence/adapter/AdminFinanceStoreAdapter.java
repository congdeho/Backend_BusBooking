package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminFinanceStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminFinanceStoreAdapter implements AdminFinanceStore {
    private final PaymentRepository payments; private final RefundRepository refunds; private final UserRepository users;
    public PageResult<Payment> searchPayments(String q,Payment.Status status,Payment.Method method,PageQuery pq){var page=payments.findAll((r,c,b)->{List<Predicate>x=new ArrayList<>();if(status!=null)x.add(b.equal(r.get("status"),status));if(method!=null)x.add(b.equal(r.get("method"),method));if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(b.or(b.like(b.lower(r.get("transactionId")),v),b.like(b.lower(r.get("booking").get("bookingCode")),v),b.like(b.lower(r.get("booking").get("user").get("fullName")),v)));}return b.and(x.toArray(Predicate[]::new));},PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"paymentTime")));return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());}
    public PageResult<Refund> searchRefunds(Refund.Status status,PageQuery pq){var page=refunds.findAll((r,c,b)->status==null?b.conjunction():b.equal(r.get("status"),status),PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"requestedAt")));return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());}
    public Optional<Long> findCancellationBookingId(Long refundId) { return refunds.findCancellationBookingId(refundId); }
    public Optional<Refund> lockRefund(Long id) { return refunds.findByIdForUpdate(id); }
    public Optional<Payment> lockPayment(Long id){return payments.findByIdForUpdate(id);} public Refund saveRefund(Refund r){return refunds.save(r);} public BigDecimal committedRefundAmount(Long id){return refunds.sumCommittedByPaymentId(id);} public BigDecimal successfulRevenue(){return payments.sumSuccessfulAmount();} public BigDecimal completedRefundAmount(){return refunds.sumCompletedAmount();} public long successfulPaymentCount(){return payments.countByStatus(Payment.Status.SUCCESS);} public long pendingRefundCount(){return refunds.countByStatus(Refund.Status.REQUESTED);} public Optional<User> findUserByEmail(String email){return users.findByEmail(email);}
}
