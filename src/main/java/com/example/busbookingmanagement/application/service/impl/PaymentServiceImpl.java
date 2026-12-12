package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.request.PaymentCreateRequest;
import com.example.busbookingmanagement.application.dto.request.VnPayCheckoutRequest;
import com.example.busbookingmanagement.application.dto.response.PaymentResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayCheckoutResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayConfirmationResponse;
import com.example.busbookingmanagement.application.dto.response.VnPayIpnResponse;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.application.service.MailService;
import com.example.busbookingmanagement.application.service.PaymentService;
import com.example.busbookingmanagement.application.service.TicketLifecycleService;
import com.example.busbookingmanagement.application.service.TripSeatInventoryService;
import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Invoice;
import com.example.busbookingmanagement.domain.model.Notification;
import com.example.busbookingmanagement.domain.model.Payment;
import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.infrastructure.integration.payment.VnPayUtil;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingSeatRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.InvoiceRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.NotificationRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNPAY_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final int PAYMENT_TTL_MINUTES = 15;

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final NotificationRepository notificationRepository;
    private final MailService mailService;
    private final TicketLifecycleService ticketLifecycleService;
    private final AuditPort auditPort;
    private final BookingSeatRepository bookingSeats;
    private final TripSeatInventoryService inventory;

    @Value("${vnpay.tmnCode:}")
    private String vnpTmnCode;

    @Value("${vnpay.returnUrl:http://localhost:3000/payment/result}")
    private String defaultReturnUrl;

    @Value("${vnpay.baseUrl:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String vnpBaseUrl;

    @Value("${vnpay.hashSecret:}")
    private String vnpHashSecret;

    @Value("${vnpay.return-confirms-payment:false}")
    private boolean returnConfirmsPayment;

    @Override
    @Transactional
    public PaymentResponse createPayment(PaymentCreateRequest request) {
        Booking booking = lockedBooking(request.bookingId());
        assertCanAccess(booking);
        if (booking.getStatus() != Booking.Status.PENDING) {
            throw new ConflictException("Chỉ có thể tạo thanh toán cho booking đang chờ thanh toán");
        }
        Payment payment = paymentRepository.save(Payment.builder()
                .booking(booking)
                .method(request.method())
                .amount(bookingAmount(booking))
                .status(Payment.Status.PENDING)
                .paymentTime(LocalDateTime.now(ZoneOffset.UTC))
                .build());
        auditPort.record("payment.create", "Payment", payment.getPaymentId().toString(),
                "method=" + payment.getMethod());
        return response(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentStatus(Long bookingId) {
        Payment payment = paymentRepository.findFirstByBookingBookingIdOrderByPaymentIdDesc(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thanh toán của booking"));
        assertCanAccess(payment.getBooking());
        return response(payment);
    }

    @Override
    @Transactional
    public VnPayCheckoutResponse createPaymentUrl(VnPayCheckoutRequest request, String clientIp) {
        requireVnPayConfiguration();
        Booking booking = lockedBooking(request.bookingId());
        assertCanAccess(booking);
        if (booking.getStatus() != Booking.Status.PENDING) {
            throw new ConflictException("Booking không còn ở trạng thái chờ thanh toán");
        }
        if (isCancelledTrip(booking)) throw new ConflictException("Chuyến đã hủy, không thể thanh toán");
        if (bookingSeats.countByBookingBookingId(booking.getBookingId()) == 0) {
            throw new ConflictException("Vui lòng chọn ghế trước khi thanh toán");
        }

        LocalDateTime nowUtc = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime nowVietnam = LocalDateTime.now(VIETNAM_ZONE);
        Payment payment = paymentRepository
                .findFirstByBookingBookingIdAndMethodAndStatusOrderByPaymentIdDesc(
                        booking.getBookingId(), Payment.Method.VNPAY, Payment.Status.PENDING)
                .orElseGet(() -> newPendingVnPayPayment(booking, nowUtc));

        LocalDateTime createdUtc = payment.getPaymentTime() == null ? nowUtc : payment.getPaymentTime();
        LocalDateTime createdAt = createdUtc.atOffset(ZoneOffset.UTC)
                .atZoneSameInstant(VIETNAM_ZONE).toLocalDateTime();
        LocalDateTime expiresAt = createdAt.plusMinutes(PAYMENT_TTL_MINUTES);
        if (!expiresAt.isAfter(nowVietnam)) {
            throw new ConflictException("Liên kết thanh toán đã hết hạn. Vui lòng liên hệ hỗ trợ để kiểm tra giao dịch");
        }
        if (payment.getMerchantReference() == null) {
            payment.setMerchantReference("BB" + payment.getPaymentId());
            payment = paymentRepository.save(payment);
        }

        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", vnpTmnCode);
        params.put("vnp_Amount", toVnPayAmount(payment.getAmount()));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", payment.getMerchantReference());
        params.put("vnp_OrderInfo", "Thanh toan ve xe " + payment.getPaymentId());
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", request.locale() == null ? "vn" : request.locale());
        params.put("vnp_ReturnUrl", defaultReturnUrl);
        params.put("vnp_IpAddr", normalizeIp(clientIp));
        params.put("vnp_CreateDate", createdAt.format(VNPAY_DATE));
        params.put("vnp_ExpireDate", expiresAt.format(VNPAY_DATE));
        if (request.bankCode() != null && !request.bankCode().isBlank()) {
            params.put("vnp_BankCode", request.bankCode());
        }

        auditPort.record("payment.checkout", "Payment", payment.getPaymentId().toString(),
                "provider=VNPAY");
        return new VnPayCheckoutResponse(payment.getPaymentId(), booking.getBookingId(),
                payment.getMerchantReference(), VnPayUtil.buildVnpayUrl(vnpBaseUrl, params, vnpHashSecret),
                expiresAt.atZone(VIETNAM_ZONE).toOffsetDateTime());
    }

    @Override
    @Transactional
    public VnPayConfirmationResponse processVnPayReturn(Map<String, String> params) {
        if (!validSignatureAndMerchant(params)) {
            return rejectedReturn("Chữ ký VNPay không hợp lệ");
        }
        String reference = params.get("vnp_TxnRef");
        Payment payment = (returnConfirmsPayment
                ? paymentRepository.findByMerchantReferenceForUpdate(reference)
                : paymentRepository.findByMerchantReference(reference)).orElse(null);
        if (payment == null) {
            return rejectedReturn("Không tìm thấy giao dịch");
        }
        if (!amountMatches(payment, params.get("vnp_Amount"))) {
            return rejectedReturn("Số tiền VNPay không khớp với booking");
        }
        if (returnConfirmsPayment && payment.getStatus() == Payment.Status.PENDING) {
            if (needsReconciliation(payment, params)) {
                return new VnPayConfirmationResponse(false, payment.getPaymentId(),
                        payment.getBooking().getBookingId(), null,
                        "Giao dịch cần đối soát. Vui lòng liên hệ hỗ trợ", Payment.Status.PENDING);
            }
            return processVerifiedPayment(payment, params);
        }

        return switch (payment.getStatus()) {
            case PENDING -> new VnPayConfirmationResponse(false, payment.getPaymentId(),
                    payment.getBooking().getBookingId(), null,
                    "Đang chờ VNPay gửi xác nhận thanh toán", Payment.Status.PENDING);
            case FAILED -> new VnPayConfirmationResponse(false, payment.getPaymentId(),
                    payment.getBooking().getBookingId(), null,
                    "Giao dịch không thành công", Payment.Status.FAILED);
            case SUCCESS -> {
                Long invoiceId = invoiceRepository.findByPaymentPaymentId(payment.getPaymentId())
                        .map(Invoice::getInvoiceId).orElse(null);
                yield new VnPayConfirmationResponse(true, payment.getPaymentId(),
                        payment.getBooking().getBookingId(), invoiceId,
                        "Giao dịch đã được xác nhận", Payment.Status.SUCCESS);
            }
        };
    }

    @Override
    @Transactional
    public VnPayIpnResponse processVnPayIpn(Map<String, String> params) {
        if (!validSignatureAndMerchant(params)) {
            return new VnPayIpnResponse("97", "Invalid Checksum");
        }
        String reference = params.get("vnp_TxnRef");
        Payment payment = paymentRepository.findByMerchantReferenceForUpdate(reference).orElse(null);
        if (payment == null) {
            return new VnPayIpnResponse("01", "Order not Found");
        }
        if (!amountMatches(payment, params.get("vnp_Amount"))) {
            return new VnPayIpnResponse("04", "Invalid Amount");
        }
        if (payment.getStatus() != Payment.Status.PENDING) {
            if (payment.getStatus() == Payment.Status.FAILED && isSuccessful(params)) {
                log.warn("Late VNPay success requires reconciliation for payment {}", payment.getPaymentId());
                return new VnPayIpnResponse("99", "Order requires reconciliation");
            }
            return new VnPayIpnResponse("02", "Order already confirmed");
        }
        if (needsReconciliation(payment, params)) {
            return new VnPayIpnResponse("99", "Order requires reconciliation");
        }
        processVerifiedPayment(payment, params);
        return new VnPayIpnResponse("00", "Confirm Success");
    }

    private VnPayConfirmationResponse rejectedReturn(String message) {
        return new VnPayConfirmationResponse(false, null, null, null, message, null);
    }

    private VnPayConfirmationResponse processVerifiedPayment(Payment payment, Map<String, String> params) {
        payment.setTransactionId(params.get("vnp_TransactionNo"));
        payment.setResponseCode(params.get("vnp_ResponseCode"));
        payment.setTransactionStatus(params.get("vnp_TransactionStatus"));
        payment.setBankCode(params.get("vnp_BankCode"));
        payment.setGatewayPayDate(parseGatewayDate(params.get("vnp_PayDate")));
        payment.setGatewayMetadata(sanitizedMetadata(params));

        boolean successful = isSuccessful(params);
        if (!successful) {
            payment.setStatus(Payment.Status.FAILED);
            paymentRepository.save(payment);
            Booking booking = payment.getBooking();
            if (booking.getStatus() == Booking.Status.PENDING) {
                var seatIds = bookingSeats.findByBookingBookingId(booking.getBookingId()).stream()
                        .map(item -> item.getSeat().getSeatId()).toList();
                if (!seatIds.isEmpty()) {
                    inventory.releaseBooking(booking.getSchedule().getScheduleId(), seatIds, booking.getBookingId());
                }
                booking.setStatus(Booking.Status.EXPIRED);
                booking.setCancellationReason("Thanh toán VNPay không thành công ("
                        + safeCode(payment.getResponseCode()) + ")");
                bookingRepository.save(booking);
            }
            auditPort.record("payment.failed", "Payment", payment.getPaymentId().toString(),
                    "provider=VNPAY,responseCode=" + safeCode(payment.getResponseCode()));
            return new VnPayConfirmationResponse(false, payment.getPaymentId(), booking.getBookingId(), null,
                    "Thanh toán không thành công", Payment.Status.FAILED);
        }

        payment.setStatus(Payment.Status.SUCCESS);
        payment.setPaymentTime(LocalDateTime.now(ZoneOffset.UTC));
        paymentRepository.save(payment);

        Booking booking = payment.getBooking();
        booking.setStatus(Booking.Status.CONFIRMED);
        bookingRepository.save(booking);
        List<Ticket> tickets = ticketLifecycleService.issueForBooking(booking.getBookingId());

        Invoice invoice = invoiceRepository.findByPaymentPaymentId(payment.getPaymentId())
                .orElseGet(() -> invoiceRepository.save(Invoice.builder()
                        .payment(payment)
                        .issuedDate(LocalDateTime.now(ZoneOffset.UTC))
                        .tax(BigDecimal.ZERO)
                        .total(payment.getAmount())
                        .invoiceNumber("INV-" + payment.getMerchantReference())
                        .build()));

        notificationRepository.save(Notification.builder()
                .user(booking.getUser())
                .title("Thanh toán thành công")
                .message("Đơn đặt vé " + booking.getBookingCode() + " đã thanh toán thành công.")
                .type(Notification.Type.EMAIL)
                .build());
        auditPort.record("payment.confirm", "Payment", payment.getPaymentId().toString(),
                "provider=VNPAY,bookingId=" + booking.getBookingId());
        sendConfirmationBestEffort(booking, payment, invoice, tickets);

        return new VnPayConfirmationResponse(true, payment.getPaymentId(), booking.getBookingId(),
                invoice.getInvoiceId(), "Thanh toán đã được xác nhận", Payment.Status.SUCCESS);
    }

    private boolean needsReconciliation(Payment payment, Map<String, String> params) {
        Booking booking = payment.getBooking();
        boolean requiresReview = "07".equals(params.get("vnp_ResponseCode"))
                || "04".equals(params.get("vnp_TransactionStatus"))
                || (isSuccessful(params) && (booking.getStatus() != Booking.Status.PENDING || isCancelledTrip(booking)));
        if (!requiresReview) return false;
        log.warn("VNPay payment {} requires reconciliation (booking status {})",
                payment.getPaymentId(), booking.getStatus());
        return true;
    }

    private boolean isCancelledTrip(Booking booking) {
        return booking.getSchedule() != null && booking.getSchedule().getStatus()
                == com.example.busbookingmanagement.domain.model.Schedule.Status.CANCELLED;
    }

    private boolean isSuccessful(Map<String, String> params) {
        return "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
    }

    private Payment newPendingVnPayPayment(Booking booking, LocalDateTime now) {
        return paymentRepository.save(Payment.builder()
                .booking(booking)
                .method(Payment.Method.VNPAY)
                .amount(bookingAmount(booking))
                .paymentTime(now)
                .status(Payment.Status.PENDING)
                .build());
    }

    private Booking lockedBooking(Long bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy booking"));
    }

    private BigDecimal bookingAmount(Booking booking) {
        Double raw = booking.getFinalAmount() != null ? booking.getFinalAmount() : booking.getTotalAmount();
        if (raw == null || raw <= 0) {
            throw new ConflictException("Booking không có số tiền hợp lệ");
        }
        return BigDecimal.valueOf(raw).setScale(2, RoundingMode.HALF_UP);
    }

    private boolean amountMatches(Payment payment, String gatewayAmount) {
        try {
            return payment.getAmount().setScale(2, RoundingMode.UNNECESSARY)
                    .compareTo(new BigDecimal(gatewayAmount).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY)) == 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String toVnPayAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact() + "";
    }

    private boolean validSignatureAndMerchant(Map<String, String> params) {
        return vnpTmnCode != null && !vnpTmnCode.isBlank()
                && vnpHashSecret != null && !vnpHashSecret.isBlank()
                && vnpTmnCode.equals(params.get("vnp_TmnCode"))
                && VnPayUtil.verifySecureHash(params, vnpHashSecret);
    }

    private void requireVnPayConfiguration() {
        if (vnpTmnCode == null || vnpTmnCode.isBlank() || vnpHashSecret == null || vnpHashSecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "VNPay chưa được cấu hình. Hãy thiết lập VNPAY_TMN_CODE và VNPAY_HASH_SECRET.");
        }
    }

    private void assertCanAccess(Booking booking) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Bạn cần đăng nhập để truy cập thanh toán");
        }
        boolean privileged = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().startsWith("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_SUPER_ADMIN")
                        || a.getAuthority().equals("ROLE_CASHIER")
                        || a.getAuthority().equals("ROLE_ACCOUNTANT"));
        if (!privileged && (booking.getUser() == null
                || !booking.getUser().getEmail().equalsIgnoreCase(auth.getName()))) {
            throw new AccessDeniedException("Bạn không có quyền truy cập thanh toán này");
        }
    }

    private String normalizeIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            return "127.0.0.1";
        }
        String first = clientIp.split(",", 2)[0].trim();
        return first.length() <= 45 ? first : first.substring(0, 45);
    }

    private LocalDateTime parseGatewayDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, VNPAY_DATE)
                    .atZone(VIETNAM_ZONE)
                    .withZoneSameInstant(ZoneOffset.UTC)
                    .toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private String sanitizedMetadata(Map<String, String> params) {
        return new TreeMap<>(params).entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("vnp_"))
                .filter(entry -> !entry.getKey().equals("vnp_SecureHash"))
                .filter(entry -> !entry.getKey().equals("vnp_SecureHashType"))
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"));
    }

    private String safeCode(String code) {
        return code == null || code.isBlank() ? "UNKNOWN" : code.replaceAll("[^A-Za-z0-9]", "");
    }

    private void sendConfirmationBestEffort(Booking booking, Payment payment, Invoice invoice, List<Ticket> tickets) {
        try {
            mailService.sendBookingEmail(booking, tickets);
            if (booking.getUser() != null && booking.getUser().getEmail() != null
                    && !booking.getUser().getEmail().isBlank()) {
                String body = "Đơn đặt vé " + booking.getBookingCode() + " đã thanh toán thành công.\n"
                        + "Mã giao dịch: " + payment.getMerchantReference() + "\n"
                        + "Số tiền: " + payment.getAmount().toPlainString() + " VND\n"
                        + "Số hóa đơn: " + invoice.getInvoiceNumber();
                mailService.sendPaymentConfirmation(booking.getUser().getEmail(),
                        "[BusBooking] Thanh toán thành công - " + booking.getBookingCode(), body);
            }
        } catch (Exception ignored) {
            // Trạng thái thanh toán không phụ thuộc vào hệ thống email.
        }
    }

    private PaymentResponse response(Payment payment) {
        return new PaymentResponse(payment.getPaymentId(), payment.getBooking().getBookingId(), payment.getMethod(),
                payment.getMerchantReference(), payment.getTransactionId(), payment.getAmount(),
                payment.getPaymentTime(), payment.getStatus());
    }

}
