package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.request.VnPayCheckoutRequest;
import com.example.busbookingmanagement.application.dto.response.VnPayIpnResponse;
import com.example.busbookingmanagement.application.service.impl.PaymentServiceImpl;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Invoice;
import com.example.busbookingmanagement.domain.model.Payment;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.infrastructure.integration.payment.VnPayUtil;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingSeatRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.InvoiceRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.NotificationRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {
    private static final String TMN_CODE = "TESTCODE";
    private static final String SECRET = "test-secret-not-used-outside-unit-tests";

    @Mock PaymentRepository payments;
    @Mock BookingRepository bookings;
    @Mock InvoiceRepository invoices;
    @Mock NotificationRepository notifications;
    @Mock MailService mail;
    @Mock TicketLifecycleService tickets;
    @Mock AuditPort audit;
    @Mock BookingSeatRepository bookingSeats;
    @Mock TripSeatInventoryService inventory;

    private PaymentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PaymentServiceImpl(payments, bookings, invoices, notifications, mail, tickets, audit, bookingSeats, inventory);
        ReflectionTestUtils.setField(service, "vnpTmnCode", TMN_CODE);
        ReflectionTestUtils.setField(service, "vnpHashSecret", SECRET);
        ReflectionTestUtils.setField(service, "defaultReturnUrl", "http://localhost:3000/payment/result");
        ReflectionTestUtils.setField(service, "vnpBaseUrl", "https://sandbox.example/pay");
    }

    @Test
    void invalidSignatureDoesNotReadOrChangePaymentState() {
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_TmnCode", TMN_CODE);
        params.put("vnp_TxnRef", "BB-1");
        params.put("vnp_Amount", "10000000");
        params.put("vnp_SecureHash", "invalid");

        VnPayIpnResponse response = service.processVnPayIpn(params);

        assertThat(response.responseCode()).isEqualTo("97");
        verifyNoInteractions(payments, bookings, invoices, notifications, tickets, audit);
    }

    @Test
    void successfulIpnIsIdempotent() {
        Payment payment = pendingPayment();
        Map<String, String> params = signedParams(Map.of(
                "vnp_TmnCode", TMN_CODE,
                "vnp_TxnRef", payment.getMerchantReference(),
                "vnp_Amount", "10000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00",
                "vnp_TransactionNo", "14567890",
                "vnp_PayDate", "20261002103000"
        ));
        when(payments.findByMerchantReferenceForUpdate(payment.getMerchantReference()))
                .thenReturn(Optional.of(payment));
        when(tickets.issueForBooking(10L)).thenReturn(java.util.List.of());
        when(invoices.findByPaymentPaymentId(30L)).thenReturn(Optional.empty());
        when(invoices.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice invoice = invocation.getArgument(0);
            invoice.setInvoiceId(40L);
            return invoice;
        });

        VnPayIpnResponse first = service.processVnPayIpn(params);
        VnPayIpnResponse replay = service.processVnPayIpn(params);

        assertThat(first.responseCode()).isEqualTo("00");
        assertThat(replay.responseCode()).isEqualTo("02");
        assertThat(payment.getStatus()).isEqualTo(Payment.Status.SUCCESS);
        verify(tickets, times(1)).issueForBooking(10L);
        verify(invoices, times(1)).save(any(Invoice.class));
        verify(notifications, times(1)).save(any());
        verify(audit, times(1)).record("payment.confirm", "Payment", "30", "provider=VNPAY,bookingId=10");
    }

    @Test
    void amountMismatchDoesNotMutatePayment() {
        Payment payment = pendingPayment();
        Map<String, String> params = signedParams(Map.of(
                "vnp_TmnCode", TMN_CODE,
                "vnp_TxnRef", payment.getMerchantReference(),
                "vnp_Amount", "999900",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        ));
        when(payments.findByMerchantReferenceForUpdate(payment.getMerchantReference()))
                .thenReturn(Optional.of(payment));

        VnPayIpnResponse response = service.processVnPayIpn(params);

        assertThat(response.responseCode()).isEqualTo("04");
        assertThat(payment.getStatus()).isEqualTo(Payment.Status.PENDING);
        verify(payments, never()).save(any());
        verifyNoInteractions(bookings, invoices, notifications, tickets, audit);
    }

    @Test
    void browserReturnWaitsForIpnWhenReturnConfirmationIsDisabled() {
        Payment payment = pendingPayment();
        Map<String, String> params = signedParams(Map.of(
                "vnp_TmnCode", TMN_CODE,
                "vnp_TxnRef", payment.getMerchantReference(),
                "vnp_Amount", "10000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        ));
        when(payments.findByMerchantReference(payment.getMerchantReference())).thenReturn(Optional.of(payment));

        var result = service.processVnPayReturn(params);

        assertThat(result.success()).isFalse();
        assertThat(result.status()).isEqualTo(Payment.Status.PENDING);
        assertThat(payment.getStatus()).isEqualTo(Payment.Status.PENDING);
        verify(payments, never()).findByMerchantReferenceForUpdate(any());
        verify(payments, never()).save(any());
        verifyNoInteractions(bookings, invoices, notifications, tickets, mail, inventory);
    }

    @Test
    void checkoutRequiresMerchantCredentialsBeforeCreatingPayment() {
        ReflectionTestUtils.setField(service, "vnpHashSecret", "");

        assertThatThrownBy(() -> service.createPaymentUrl(new VnPayCheckoutRequest(10L, null, null), "127.0.0.1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(503));
        verifyNoInteractions(payments, bookings, tickets, mail, inventory);
    }

    private Payment pendingPayment() {
        User user = User.builder().userId(5L).email("customer@example.com").build();
        Booking booking = Booking.builder()
                .bookingId(10L)
                .bookingCode("BK-10")
                .user(user)
                .status(Booking.Status.PENDING)
                .finalAmount(100000D)
                .build();
        return Payment.builder()
                .paymentId(30L)
                .booking(booking)
                .method(Payment.Method.VNPAY)
                .merchantReference("BB-20261002-10-30")
                .amount(new BigDecimal("100000.00"))
                .paymentTime(LocalDateTime.now())
                .status(Payment.Status.PENDING)
                .build();
    }

    private Map<String, String> signedParams(Map<String, String> values) {
        String url = VnPayUtil.buildVnpayUrl("https://sandbox.example/pay", values, SECRET);
        return Arrays.stream(URI.create(url).getRawQuery().split("&"))
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(
                        pair -> URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        pair -> pair.length == 1 ? "" : URLDecoder.decode(pair[1], StandardCharsets.UTF_8),
                        (left, right) -> right,
                        TreeMap::new));
    }
}
