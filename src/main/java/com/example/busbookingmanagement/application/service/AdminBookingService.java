package com.example.busbookingmanagement.application.service;
import com.example.busbookingmanagement.application.common.*;import com.example.busbookingmanagement.application.dto.admin.*;import com.example.busbookingmanagement.application.exception.*;import com.example.busbookingmanagement.application.port.out.AuditPort;import com.example.busbookingmanagement.domain.model.*;import com.example.busbookingmanagement.infrastructure.persistence.repository.*;import jakarta.persistence.criteria.Predicate;import lombok.RequiredArgsConstructor;import org.springframework.data.domain.*;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.time.*;import java.util.*;
@Service @RequiredArgsConstructor
public class AdminBookingService{
 private final RefundRepository refunds;
 private final NotificationRepository notifications;
 private final MailService mail;
 private final BookingRepository bookings;private final BookingSeatRepository bookingSeats;private final ScheduleRepository trips;private final UserRepository users;private final SeatRepository seats;private final PromotionRepository promotions;private final PaymentRepository payments;private final BookingHistoryRepository history;private final TripSeatInventoryService inventory;private final TicketLifecycleService ticketLifecycle;private final AuditPort audit;
 @Transactional(readOnly=true)public PageResult<AdminBookingResponse> search(String q,Booking.Status status,Long tripId,PageQuery pq){Set<Long> scoped=AdminDepotAccess.depotIds();Page<Booking>p=bookings.findAll((r,c,b)->{List<Predicate>x=new ArrayList<>();if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(b.or(b.like(b.lower(r.get("bookingCode")),v),b.like(b.lower(r.get("user").get("fullName")),v),b.like(b.lower(r.get("user").get("phone")),v)));}if(status!=null)x.add(b.equal(r.get("status"),status));if(!scoped.isEmpty())x.add(r.get("schedule").get("depot").get("depotId").in(scoped));if(tripId!=null)x.add(b.equal(r.get("schedule").get("scheduleId"),tripId));return b.and(x.toArray(Predicate[]::new));},PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"bookingDate")));return new PageResult<>(p.getContent().stream().map(this::response).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
 @Transactional public AdminBookingResponse createCounter(CounterBookingRequest r){User user=users.findById(r.customerId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy khách hàng"));Schedule trip=lockTrip(r.tripId());if(trip.getStatus()!=Schedule.Status.OPEN_FOR_SALE&&trip.getStatus()!=Schedule.Status.BOARDING)throw new ConflictException("Chuyến chưa mở bán");List<Seat> selected=seats.findAllById(r.seatIds());if(selected.size()!=new HashSet<>(r.seatIds()).size())throw new ResourceNotFoundException("Không tìm thấy ghế");double total=Optional.ofNullable(trip.getRoute().getBasePrice()).orElse(0d)*selected.size();Booking b=Booking.builder().bookingCode("BK-"+LocalDate.now().toString().replace("-","")+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase()).user(user).schedule(trip).promotion(r.promotionId()==null?null:promotions.findById(r.promotionId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy khuyến mãi"))).bookingDate(LocalDateTime.now()).status(Boolean.TRUE.equals(r.paidCash())?Booking.Status.CONFIRMED:Booking.Status.PENDING).salesChannel(Booking.SalesChannel.COUNTER).totalAmount(total).discountAmount(0d).finalAmount(total).build();b=bookings.save(b);inventory.reserveForBooking(trip.getScheduleId(),r.seatIds(),b);for(Seat seat:selected)bookingSeats.save(BookingSeat.builder().booking(b).seat(seat).build());if(Boolean.TRUE.equals(r.paidCash())){payments.save(Payment.builder().booking(b).method(Payment.Method.CASH).amount(java.math.BigDecimal.valueOf(total)).status(Payment.Status.SUCCESS).paymentTime(LocalDateTime.now()).build());ticketLifecycle.issueForBooking(b.getBookingId());}history.save(BookingHistory.builder().booking(b).fromStatus("NEW").toStatus(b.getStatus().name()).reason("Bán tại quầy").occurredAt(Instant.now()).build());audit.record("booking.counter.create","Booking",b.getBookingId().toString(),"tripId="+r.tripId()+";seatCount="+selected.size());return response(b);}
 @Transactional
 public AdminBookingResponse cancel(Long id, String reason) {
     if (reason == null || reason.isBlank()) throw new ConflictException("Phải nhập lý do hủy đơn");
     // Checkout and callbacks also contend on the booking row before changing its state.
     Booking booking = bookings.findByIdForUpdate(id)
             .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt vé"));
     Schedule trip = lockTrip(booking.getSchedule().getScheduleId());
     Booking.Status previous = booking.getStatus();
     if (previous == Booking.Status.CANCELLED) return response(booking);
     if (previous != Booking.Status.PENDING && previous != Booking.Status.CONFIRMED) {
         throw new ConflictException("Không thể hủy đơn ở trạng thái hiện tại");
     }
     if (EnumSet.of(Schedule.Status.DEPARTED, Schedule.Status.ARRIVED, Schedule.Status.COMPLETED).contains(trip.getStatus())) {
         throw new ConflictException("Không thể hủy đơn sau khi chuyến đã khởi hành");
     }
     return finalizeCancellation(booking, trip, reason.trim());
 }

 void completeRefundedCancellation(Booking booking, Schedule trip, String reason) {
     if (booking.getStatus() != Booking.Status.CONFIRMED) {
         throw new ConflictException("Đơn đã thay đổi trạng thái trong quá trình xử lý hoàn tiền");
     }
     finalizeCancellation(booking, trip, reason);
 }

 private AdminBookingResponse finalizeCancellation(Booking booking, Schedule trip, String cancellationReason) {
     Long id = booking.getBookingId();
     Booking.Status previous = booking.getStatus();
     if (payments.existsByBookingBookingIdAndStatusAndMerchantReferenceIsNotNull(id, Payment.Status.PENDING)) {
         throw new ConflictException("Đơn có giao dịch VNPay đang chờ xác nhận. Hãy đối soát trước khi hủy");
     }

     List<Payment> successful = payments.findByBookingBookingIdAndStatus(id, Payment.Status.SUCCESS);
     boolean awaitingRefund = successful.stream().anyMatch(payment -> payment.getAmount()
             .compareTo(refunds.sumCompletedByPaymentId(payment.getPaymentId())) > 0);
     if (awaitingRefund) {
         throw new ConflictException("Đơn đã thanh toán. Hãy xử lý và ghi nhận hoàn đủ tiền trong mục Tài chính trước khi hủy");
     }

     ticketLifecycle.cancelBookingTickets(id, cancellationReason);
     List<Long> seatIds = bookingSeats.findByBookingBookingId(id).stream().map(link -> link.getSeat().getSeatId()).toList();
     inventory.releaseBooking(trip.getScheduleId(), seatIds, id);
     booking.setStatus(Booking.Status.CANCELLED);
     booking.setCancellationReason(cancellationReason);
     Booking saved = bookings.save(booking);
     history.save(BookingHistory.builder().booking(saved).fromStatus(previous.name()).toStatus(saved.getStatus().name())
             .reason(cancellationReason).occurredAt(Instant.now()).build());
     audit.record("booking.cancel", "Booking", id.toString(), "reason=" + cancellationReason.replaceAll("[\r\n]", " "));
     notifyCancellation(saved, cancellationReason);
     return response(saved);
 }

 private Schedule lockTrip(Long tripId) {
     Schedule trip = trips.findByIdForUpdate(tripId)
             .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến"));
     AdminDepotAccess.require(trip.getDepot());
     return trip;
 }

 private void notifyCancellation(Booking booking, String reason) {
     String title = "Đơn đặt vé đã hủy";
     String body = "Đơn đặt vé " + booking.getBookingCode() + " đã hủy. Lý do: " + reason;
     String email = booking.getUser().getEmail();
     notifications.save(Notification.builder().user(booking.getUser()).title(title).message(body)
             .type(Notification.Type.SYSTEM).sentAt(LocalDateTime.now()).build());
     if (email != null && !email.isBlank()) {
         mail.sendPaymentConfirmation(email, title, body);
     }
 }

 private AdminBookingResponse response(Booking b){Route r=b.getSchedule().getRoute();return new AdminBookingResponse(b.getBookingId(),b.getBookingCode(),b.getUser().getUserId(),b.getUser().getFullName(),b.getUser().getPhone(),b.getSchedule().getScheduleId(),r.getStartPoint()+" → "+r.getEndPoint(),b.getSchedule().getDepartureTime(),bookingSeats.findByBookingBookingId(b.getBookingId()).stream().map(x->x.getSeat().getSeatNumber()).toList(),b.getStatus(),b.getSalesChannel(),b.getTotalAmount(),b.getDiscountAmount(),b.getFinalAmount(),b.getCancellationReason(),b.getVersion());}
}
