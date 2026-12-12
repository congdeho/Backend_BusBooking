package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.RefundRequest;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class AdminFinanceServiceTest {
    @Test
    void requestRefundRejectsAmountGreaterThanRemainingPayment() {
        Payment payment = successfulPayment("500000");
        FakeFinanceStore store = new FakeFinanceStore(payment, new BigDecimal("200000"));
        AdminFinanceService service = new AdminFinanceService(store, new NoopAudit(), null, null);

        assertThatThrownBy(() -> service.request(new RefundRequest(10L, new BigDecimal("300001"), "Khách đổi chuyến")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("vượt quá");
        assertThat(store.saved).isNull();
    }

    @Test
    void requestRefundPersistsWithinLockedPaymentBoundary() {
        Payment payment = successfulPayment("500000");
        FakeFinanceStore store = new FakeFinanceStore(payment, new BigDecimal("100000"));
        AdminFinanceService service = new AdminFinanceService(store, new NoopAudit(), null, null);

        var result = service.request(new RefundRequest(10L, new BigDecimal("250000"), "Hủy theo yêu cầu"));

        assertThat(result.amount()).isEqualByComparingTo("250000");
        assertThat(result.status()).isEqualTo(Refund.Status.REQUESTED);
        assertThat(store.saved).isNotNull();
    }

    private Payment successfulPayment(String amount) {
        User user = User.builder().userId(7L).fullName("Khách demo").email("customer@example.com").build();
        Booking booking = Booking.builder().bookingId(5L).bookingCode("BK-DEMO").user(user).build();
        return Payment.builder().paymentId(10L).booking(booking).amount(new BigDecimal(amount)).status(Payment.Status.SUCCESS).build();
    }

    private static class FakeFinanceStore implements AdminFinanceStore {
        private final Payment payment; private final BigDecimal committed; private Refund saved;
        FakeFinanceStore(Payment payment, BigDecimal committed) { this.payment = payment; this.committed = committed; }
        public PageResult<Payment> searchPayments(String q, Payment.Status s, Payment.Method m, PageQuery p){return new PageResult<>(List.of(),0,p.size(),0,0);}
        public PageResult<Refund> searchRefunds(Refund.Status s,PageQuery p){return new PageResult<>(List.of(),0,p.size(),0,0);}
        public Optional<Payment> lockPayment(Long id){return Optional.of(payment);}
        public Optional<Long> findCancellationBookingId(Long refundId){return Optional.empty();}
        public Optional<Refund> lockRefund(Long id){return Optional.empty();}
        public Refund saveRefund(Refund refund){refund.setRefundId(1L);saved=refund;return refund;}
        public BigDecimal committedRefundAmount(Long id){return committed;}
        public BigDecimal successfulRevenue(){return BigDecimal.ZERO;}
        public BigDecimal completedRefundAmount(){return BigDecimal.ZERO;}
        public long successfulPaymentCount(){return 0;}
        public long pendingRefundCount(){return 0;}
        public Optional<User> findUserByEmail(String email){return Optional.empty();}
    }

    private static class NoopAudit implements AuditPort {
        public void record(String a,String r,String id,String d){}
        public PageResult<AuditLog> search(String a,String r,Long u,PageQuery p){return new PageResult<>(List.of(),0,p.size(),0,0);}
    }
}
