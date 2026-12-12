package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.math.BigDecimal;
import java.util.Optional;

public interface AdminFinanceStore {
    PageResult<Payment> searchPayments(String query, Payment.Status status, Payment.Method method, PageQuery pageQuery);
    PageResult<Refund> searchRefunds(Refund.Status status, PageQuery pageQuery);
    Optional<Payment> lockPayment(Long id);
    Optional<Long> findCancellationBookingId(Long refundId);
    Optional<Refund> lockRefund(Long id);
    Refund saveRefund(Refund refund);
    BigDecimal committedRefundAmount(Long paymentId);
    BigDecimal successfulRevenue();
    BigDecimal completedRefundAmount();
    long successfulPaymentCount();
    long pendingRefundCount();
    Optional<User> findUserByEmail(String email);
}
