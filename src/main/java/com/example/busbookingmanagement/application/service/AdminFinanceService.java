package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;

@Service @RequiredArgsConstructor
public class AdminFinanceService {
    private final AdminFinanceStore store; private final AuditPort audit;
    @Transactional(readOnly=true) public FinanceSummaryResponse summary(){BigDecimal revenue=store.successfulRevenue(),refunded=store.completedRefundAmount();return new FinanceSummaryResponse(revenue,refunded,revenue.subtract(refunded),store.successfulPaymentCount(),store.pendingRefundCount());}
    @Transactional(readOnly=true) public PageResult<AdminPaymentResponse> payments(String q,Payment.Status status,Payment.Method method,PageQuery pq){var p=store.searchPayments(q,status,method,pq);return new PageResult<>(p.content().stream().map(this::payment).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional(readOnly=true) public PageResult<AdminRefundResponse> refunds(Refund.Status status,PageQuery pq){var p=store.searchRefunds(status,pq);return new PageResult<>(p.content().stream().map(this::refund).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional public AdminRefundResponse request(RefundRequest r){Payment p=store.lockPayment(r.paymentId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy thanh toán"));if(p.getStatus()!=Payment.Status.SUCCESS)throw new ConflictException("Chỉ thanh toán thành công mới được hoàn tiền");BigDecimal paid=p.getAmount(),committed=store.committedRefundAmount(p.getPaymentId());if(r.amount().compareTo(paid.subtract(committed))>0)throw new ConflictException("Số tiền hoàn vượt quá số dư có thể hoàn");Refund x=store.saveRefund(Refund.builder().payment(p).amount(r.amount()).reason(r.reason()).requestedByUserId(actor()).build());audit.record("finance.refund.request","Refund",x.getRefundId().toString(),"paymentId="+p.getPaymentId()+";amount="+r.amount());return refund(x);}
    @Transactional public AdminRefundResponse decide(Long id,RefundDecisionRequest r){Refund x=store.findRefund(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy yêu cầu hoàn tiền"));if(x.getStatus()==Refund.Status.REQUESTED&&(r.status()==Refund.Status.APPROVED||r.status()==Refund.Status.REJECTED)){x.setStatus(r.status());x.setDecidedByUserId(actor());x.setDecisionNote(r.note());x.setDecidedAt(Instant.now());}else if(x.getStatus()==Refund.Status.APPROVED&&r.status()==Refund.Status.COMPLETED){x.setStatus(Refund.Status.COMPLETED);x.setDecisionNote(r.note());x.setCompletedAt(Instant.now());}else throw new ConflictException("Chuyển trạng thái hoàn tiền không hợp lệ");x=store.saveRefund(x);audit.record("finance.refund.status","Refund",id.toString(),"status="+r.status());return refund(x);}
    private Long actor(){var a=SecurityContextHolder.getContext().getAuthentication();return a==null?null:store.findUserByEmail(a.getName()).map(User::getUserId).orElse(null);}
    private AdminPaymentResponse payment(Payment p){BigDecimal amount=p.getAmount(),remaining=amount.subtract(store.committedRefundAmount(p.getPaymentId())).max(BigDecimal.ZERO);return new AdminPaymentResponse(p.getPaymentId(),p.getBooking().getBookingId(),p.getBooking().getBookingCode(),p.getBooking().getUser().getUserId(),p.getBooking().getUser().getFullName(),p.getMethod(),p.getTransactionId(),amount,remaining,p.getPaymentTime(),p.getStatus());}
    private AdminRefundResponse refund(Refund r){return new AdminRefundResponse(r.getRefundId(),r.getPayment().getPaymentId(),r.getPayment().getBooking().getBookingCode(),r.getAmount(),r.getReason(),r.getStatus(),r.getRequestedByUserId(),r.getDecidedByUserId(),r.getDecisionNote(),r.getRequestedAt(),r.getDecidedAt(),r.getCompletedAt(),r.getVersion());}
}
