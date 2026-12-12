package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.CustomerCancellationResponse;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.domain.model.Booking;
import com.example.busbookingmanagement.domain.model.Payment;
import com.example.busbookingmanagement.domain.model.Refund;
import com.example.busbookingmanagement.domain.model.Schedule;
import com.example.busbookingmanagement.domain.model.Ticket;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PaymentRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.RefundRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ScheduleRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerBookingCancellationService {
    private static final List<Ticket.Status> USED_TICKETS = List.of(Ticket.Status.BOARDED, Ticket.Status.USED);
    private static final List<Schedule.Status> ACTIVE_TRIPS = List.of(Schedule.Status.SCHEDULED,
            Schedule.Status.OPEN_FOR_SALE, Schedule.Status.BOARDING, Schedule.Status.DELAYED);

    private final BookingRepository bookings;
    private final ScheduleRepository schedules;
    private final TicketRepository tickets;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final AuditPort audit;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CustomerCancellationResponse request(Long bookingId, String reason) {
        Booking booking = lockBooking(bookingId);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !booking.getUser().getEmail().equalsIgnoreCase(auth.getName())) {
            throw new AccessDeniedException("Bạn chỉ có thể yêu cầu hủy vé của mình");
        }
        Optional<Refund> existing = latest(bookingId).filter(refund -> refund.getStatus() != Refund.Status.REJECTED);
        if (existing.isPresent()) return CustomerCancellationResponse.from(existing.get());

        Schedule trip = lockTrip(booking);
        validateApproval(booking, trip);
        if (!beforeCustomerCutoff(trip)) {
            throw new ConflictException("Chỉ nhận yêu cầu hủy vé trước giờ khởi hành ít nhất 24 giờ");
        }
        List<Payment> successful = payments.findByBookingBookingIdAndStatus(bookingId, Payment.Status.SUCCESS);
        if (successful.size() != 1 || successful.get(0).getMethod() != Payment.Method.VNPAY) {
            throw new ConflictException("Chỉ hỗ trợ yêu cầu hủy cho đơn có một giao dịch VNPay thành công");
        }
        Payment payment = payments.findByIdForUpdate(successful.get(0).getPaymentId()).orElseThrow();
        var completed = refunds.sumCompletedByPaymentId(payment.getPaymentId());
        var committed = refunds.sumCommittedByPaymentId(payment.getPaymentId());
        if (committed.compareTo(completed) > 0) {
            throw new ConflictException("Giao dịch đang có yêu cầu hoàn tiền. Vui lòng liên hệ bộ phận hỗ trợ");
        }
        var remaining = payment.getAmount().subtract(completed);
        if (remaining.signum() <= 0) {
            throw new ConflictException("Giao dịch đã được hoàn đủ. Vui lòng liên hệ bộ phận hỗ trợ để hủy vé");
        }
        Refund refund = refunds.save(Refund.builder().payment(payment).amount(remaining).reason(reason.trim())
                .requestedByUserId(booking.getUser().getUserId()).bookingCancellation(true).build());
        audit.record("booking.cancel.request", "Booking", bookingId.toString(), "refundId=" + refund.getRefundId());
        return CustomerCancellationResponse.from(refund);
    }

    public Optional<Refund> latest(Long bookingId) {
        return refunds.findFirstByPaymentBookingBookingIdAndBookingCancellationTrueOrderByRefundIdDesc(bookingId);
    }

    public boolean canRequest(Booking booking, Refund request, List<Ticket> bookingTickets) {
        if (!canCancelBeforeDeparture(booking, booking.getSchedule()) || !beforeCustomerCutoff(booking.getSchedule())
                || (request != null && request.getStatus() != Refund.Status.REJECTED)
                || bookingTickets.stream().anyMatch(ticket -> USED_TICKETS.contains(ticket.getStatus()))
                || hasPendingVnPay(booking.getBookingId())) {
            return false;
        }
        List<Payment> successful = payments.findByBookingBookingIdAndStatus(booking.getBookingId(), Payment.Status.SUCCESS);
        if (successful.size() != 1 || successful.get(0).getMethod() != Payment.Method.VNPAY) return false;
        Payment payment = successful.get(0);
        var completed = refunds.sumCompletedByPaymentId(payment.getPaymentId());
        return payment.getAmount().compareTo(completed) > 0
                && refunds.sumCommittedByPaymentId(payment.getPaymentId()).compareTo(completed) == 0;
    }

    Booking lockBooking(Long bookingId) {
        return bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt vé"));
    }

    Schedule lockTrip(Booking booking) {
        return schedules.findByIdForUpdate(booking.getSchedule().getScheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến"));
    }

    void validateApproval(Booking booking, Schedule trip) {
        if (!canCancelBeforeDeparture(booking, trip)) {
            throw new ConflictException("Chỉ xử lý yêu cầu hủy cho đơn đã xác nhận trước khi chuyến khởi hành");
        }
        if (tickets.existsByBookingBookingIdAndStatusIn(booking.getBookingId(), USED_TICKETS)) {
            throw new ConflictException("Đơn có khách đã lên xe hoặc vé đã sử dụng");
        }
        if (hasPendingVnPay(booking.getBookingId())) {
            throw new ConflictException("Đơn còn giao dịch VNPay cần đối soát trước khi hoàn tiền");
        }
    }

    private boolean hasPendingVnPay(Long bookingId) {
        return payments.existsByBookingBookingIdAndStatusAndMerchantReferenceIsNotNull(bookingId, Payment.Status.PENDING);
    }

    private boolean canCancelBeforeDeparture(Booking booking, Schedule trip) {
        return booking.getStatus() == Booking.Status.CONFIRMED && trip != null && trip.getStatus() != null
                && ACTIVE_TRIPS.contains(trip.getStatus())
                && trip.getDepartureTime() != null && trip.getDepartureTime().isAfter(LocalDateTime.now());
    }

    private boolean beforeCustomerCutoff(Schedule trip) {
        return !trip.getDepartureTime().isBefore(LocalDateTime.now().plusHours(24));
    }
}
