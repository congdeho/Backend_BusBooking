package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;

@Service @RequiredArgsConstructor
public class AdminFinanceService {
    private final AdminFinanceStore store;
    private final AuditPort audit;
    private final CustomerBookingCancellationService cancellations;
    private final AdminBookingService adminBookings;
    @Transactional(readOnly=true) public FinanceSummaryResponse summary(){AdminDepotAccess.requireGlobal();BigDecimal revenue=store.successfulRevenue(),refunded=store.completedRefundAmount();return new FinanceSummaryResponse(revenue,refunded,revenue.subtract(refunded),store.successfulPaymentCount(),store.pendingRefundCount());}
    @Transactional(readOnly=true) public PageResult<AdminPaymentResponse> payments(String q,Payment.Status status,Payment.Method method,PageQuery pq){AdminDepotAccess.requireGlobal();var p=store.searchPayments(q,status,method,pq);return new PageResult<>(p.content().stream().map(this::payment).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional(readOnly=true) public PageResult<AdminRefundResponse> refunds(Refund.Status status,PageQuery pq){AdminDepotAccess.requireGlobal();var p=store.searchRefunds(status,pq);return new PageResult<>(p.content().stream().map(this::refund).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional public AdminRefundResponse request(RefundRequest r){AdminDepotAccess.requireGlobal();Payment p=store.lockPayment(r.paymentId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy thanh toán"));if(p.getStatus()!=Payment.Status.SUCCESS)throw new ConflictException("Chỉ thanh toán thành công mới được hoàn tiền");BigDecimal paid=p.getAmount(),committed=store.committedRefundAmount(p.getPaymentId());if(r.amount().compareTo(paid.subtract(committed))>0)throw new ConflictException("Số tiền hoàn vượt quá số dư có thể hoàn");Refund x=store.saveRefund(Refund.builder().payment(p).amount(r.amount()).reason(r.reason()).requestedByUserId(actor()).build());audit.record("finance.refund.request","Refund",x.getRefundId().toString(),"paymentId="+p.getPaymentId()+";amount="+r.amount());return refund(x);}
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminRefundResponse decide(Long id, RefundDecisionRequest request) {
        AdminDepotAccess.requireGlobal();
        Booking booking = store.findCancellationBookingId(id).map(cancellations::lockBooking).orElse(null);
        Schedule trip = booking == null ? null : cancellations.lockTrip(booking);
        Refund refund = store.lockRefund(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu hoàn tiền"));
        Refund.Status target = request.status();
        if (refund.isBookingCancellation() && refund.getStatus() == target && target != Refund.Status.REQUESTED) {
            return refund(refund);
        }
        if (refund.getStatus() == Refund.Status.REQUESTED && (target == Refund.Status.APPROVED || target == Refund.Status.REJECTED)) {
            if (booking != null && target == Refund.Status.APPROVED) cancellations.validateApproval(booking, trip);
            refund.setDecidedByUserId(actor());
            refund.setDecidedAt(Instant.now());
        } else if (refund.getStatus() == Refund.Status.APPROVED && target == Refund.Status.COMPLETED) {
            refund.setCompletedAt(Instant.now());
        } else {
            throw new ConflictException("Chuyển trạng thái hoàn tiền không hợp lệ");
        }
        refund.setStatus(target);
        refund.setDecisionNote(request.note().trim());
        Refund saved = store.saveRefund(refund);
        if (booking != null && target == Refund.Status.COMPLETED) {
            adminBookings.completeRefundedCancellation(booking, trip, refund.getReason());
        }
        audit.record("finance.refund.status", "Refund", id.toString(), "status=" + target);
        return refund(saved);
    }
    private Long actor(){var a=SecurityContextHolder.getContext().getAuthentication();return a==null?null:store.findUserByEmail(a.getName()).map(User::getUserId).orElse(null);}
    private AdminPaymentResponse payment(Payment p){BigDecimal amount=p.getAmount(),remaining=amount.subtract(store.committedRefundAmount(p.getPaymentId())).max(BigDecimal.ZERO);return new AdminPaymentResponse(p.getPaymentId(),p.getBooking().getBookingId(),p.getBooking().getBookingCode(),p.getBooking().getUser().getUserId(),p.getBooking().getUser().getFullName(),p.getMethod(),p.getTransactionId(),amount,remaining,p.getPaymentTime(),p.getStatus());}
    private AdminRefundResponse refund(Refund r) {
        Payment p = r.getPayment();
        return new AdminRefundResponse(r.getRefundId(), p.getPaymentId(), p.getBooking().getBookingCode(), r.getAmount(),
                r.getReason(), r.getStatus(), r.getRequestedByUserId(), r.getDecidedByUserId(), r.getDecisionNote(),
                r.getRequestedAt(), r.getDecidedAt(), r.getCompletedAt(), r.getVersion(), r.isBookingCancellation(),
                p.getTransactionId(), p.getMerchantReference());
    }
}
