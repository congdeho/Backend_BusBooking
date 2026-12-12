package com.example.busbookingmanagement.application.service;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.transaction.annotation.Isolation;
import com.example.busbookingmanagement.application.common.*;import com.example.busbookingmanagement.application.dto.admin.*;import com.example.busbookingmanagement.application.exception.*;import com.example.busbookingmanagement.application.port.out.AuditPort;import com.example.busbookingmanagement.domain.model.*;import com.example.busbookingmanagement.infrastructure.persistence.repository.*;import jakarta.persistence.criteria.Predicate;import lombok.RequiredArgsConstructor;import org.springframework.data.domain.*;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.time.Instant;import java.util.*;
@Service @RequiredArgsConstructor
public class TicketLifecycleService{
 private static final List<Schedule.Status> BOARDING_STATUSES = List.of(Schedule.Status.BOARDING, Schedule.Status.DEPARTED);
 private static final Set<Ticket.Status> ROTATABLE_TICKET_STATUSES = EnumSet.of(
         Ticket.Status.ISSUED, Ticket.Status.BOOKED, Ticket.Status.CHECKED_IN);
 private static final Set<Schedule.Status> ROTATABLE_TRIP_STATUSES = EnumSet.of(
         Schedule.Status.SCHEDULED, Schedule.Status.OPEN_FOR_SALE, Schedule.Status.BOARDING, Schedule.Status.DELAYED);
 private final TicketRepository tickets;
 private final RefundRepository refunds;
 private final ScheduleRepository schedules;private final BookingRepository bookings;private final BookingSeatRepository bookingSeats;private final TicketEventRepository events;private final CheckInRecordRepository scans;private final TicketQrService qr;private final AuditPort audit;
 @Transactional public List<Ticket> issueForBooking(Long bookingId){Booking b=bookings.findByIdForUpdate(bookingId).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy booking"));
     if(b.getStatus()!=Booking.Status.CONFIRMED||b.getSchedule().getStatus()==Schedule.Status.CANCELLED)throw new ConflictException("Chỉ phát hành vé cho đơn đã xác nhận trên chuyến còn hiệu lực");
     List<Ticket> existing=tickets.findByBookingBookingId(bookingId);if(!existing.isEmpty())return existing;List<BookingSeat> bs=bookingSeats.findByBookingBookingId(bookingId);if(bs.isEmpty())throw new ConflictException("Booking chưa có ghế");double each=b.getFinalAmount()==null?0:b.getFinalAmount()/bs.size();List<Ticket> issued=new ArrayList<>();for(BookingSeat x:bs){Ticket t=tickets.save(Ticket.builder().ticketCode(code()).booking(b).seat(x.getSeat()).price(each).qrNonce(nonce()).issuedAt(Instant.now()).status(Ticket.Status.ISSUED).build());qr.generateAndSaveQrForTicket(t.getTicketId(),null);events.save(event(t,"ISSUED",null,Ticket.Status.ISSUED,null,null));issued.add(tickets.findById(t.getTicketId()).orElseThrow());}audit.record("ticket.issue","Booking",bookingId.toString(),"count="+issued.size());return issued;}
 @Transactional public List<AdminTicketResponse> issueResponses(Long bookingId){
    Booking booking=bookings.findByIdForUpdate(bookingId).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy đơn đặt vé"));
    lockTrip(booking.getSchedule().getScheduleId());
    return issueForBooking(bookingId).stream().map(this::response).toList();}
 @Transactional
 public void cancelBookingTickets(Long bookingId, String reason) {
     List<Ticket> issued = tickets.findByBookingForUpdate(bookingId);
     if (issued.stream().anyMatch(t -> t.getStatus() == Ticket.Status.BOARDED || t.getStatus() == Ticket.Status.USED)) {
         throw new ConflictException("Đơn có khách đã lên xe hoặc vé đã sử dụng");
     }
     for (Ticket ticket : issued) {
         Ticket.Status previous = ticket.getStatus();
         if (previous == Ticket.Status.CANCELLED || previous == Ticket.Status.REFUNDED) continue;
         ticket.setStatus(Ticket.Status.CANCELLED);
         ticket.setQrNonce(null);
         ticket.setQrPayload(null);
         ticket.setQrCode(null);
         events.save(event(ticket, "CANCELLED", previous, Ticket.Status.CANCELLED, null, reason));
     }
 }

 @Transactional(readOnly = true)
 public Map<String, String> qrDetails(Long id) {
     Ticket ticket = tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé"));
     AdminDepotAccess.require(ticket.getBooking().getSchedule().getDepot());
     return Map.of("payload", Objects.toString(ticket.getQrPayload(), ""), "imageBase64", Objects.toString(ticket.getQrCode(), ""));
 }

 @Transactional(isolation = Isolation.READ_COMMITTED)
 public AdminTicketResponse reissue(Long id) {
     Long tripId = tickets.findTripIdByTicketId(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé"));
     Schedule trip = lockTrip(tripId);
     Ticket ticket = tickets.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé"));
     if (!canRotateQr(ticket, trip)) {
         throw new ConflictException("Chỉ đổi mã QR cho vé còn hiệu lực và khách chưa lên xe");
     }
     ticket.setQrNonce(nonce());
     qr.generateAndSaveQrForTicket(id, null);
     events.save(event(ticket, "REISSUED", ticket.getStatus(), ticket.getStatus(), null, null));
     audit.record("ticket.reissue", "Ticket", id.toString(), "");
     return response(ticket);
 }
 @Transactional(readOnly=true)public PageResult<AdminTicketResponse> search(String q,Ticket.Status status,Long tripId,PageQuery pq){Set<Long> scoped=AdminDepotAccess.depotIds();Page<Ticket>p=tickets.findAll((r,c,b)->{List<Predicate>x=new ArrayList<>();if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(b.or(b.like(b.lower(r.get("ticketCode")),v),b.like(b.lower(r.get("booking").get("bookingCode")),v),b.like(b.lower(r.get("booking").get("user").get("fullName")),v)));}if(status!=null)x.add(b.equal(r.get("status"),status));if(!scoped.isEmpty())x.add(r.get("booking").get("schedule").get("depot").get("depotId").in(scoped));if(tripId!=null)x.add(b.equal(r.get("booking").get("schedule").get("scheduleId"),tripId));return b.and(x.toArray(Predicate[]::new));},PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"ticketId")));return new PageResult<>(p.getContent().stream().map(this::response).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
 @Transactional(isolation = Isolation.READ_COMMITTED)
 public TicketScanResponse scan(String idempotencyKey, TicketScanRequest request) {
     if (idempotencyKey == null || idempotencyKey.isBlank()) {
         throw new IllegalArgumentException("Idempotency-Key is required");
     }
     boolean boarding = request.action() == TicketScanRequest.Action.BOARD;
     if (boarding && request.tripId() == null) {
         throw new IllegalArgumentException("Chọn chuyến trước khi xác nhận lên xe");
     }
     TicketQrService.VerifiedQr verified = qr.verify(request.qrPayload());
     var previous = scans.findByIdempotencyKey(idempotencyKey);
     if (previous.isPresent()) return replayScan(previous.get(), verified, request);

     Long tripId = tickets.findTripIdByTicketCode(verified.ticketCode())
             .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé"));
     Schedule trip = lockTrip(tripId);
     Schedule boardingTrip = boarding ? trip : null;
     // A competing scan may have committed while this request waited for the trip lock.
     previous = scans.findByIdempotencyKey(idempotencyKey);
     if (previous.isPresent()) return replayScan(previous.get(), verified, request);

     Ticket ticket = tickets.findByTicketCodeForUpdate(verified.ticketCode())
             .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé"));
     if (hasApprovedCancellation(ticket)) {
         throw new ConflictException("Vé đang được xử lý hoàn tiền và tạm dừng sử dụng");
     }
     if (!Objects.equals(ticket.getQrNonce(), verified.nonce())) {
         throw new ConflictException("QR đã bị thu hồi hoặc phát hành lại");
     }
     if (boardingTrip != null && !Objects.equals(boardingTrip.getScheduleId(), request.tripId())) {
         TicketTripInfo correctTrip = tripInfo(boardingTrip);
         String bus = correctTrip.licensePlate() == null ? "" : ", xe " + correctTrip.licensePlate();
         throw new ConflictException("Vé thuộc chuyến #" + correctTrip.tripId() + bus + ". Hãy chọn đúng chuyến để quét.");
     }

     Ticket.Status from = ticket.getStatus();
     if (boarding && from == Ticket.Status.BOARDED) {
         Instant firstScan = scans.findFirstByTicketTicketIdAndActionOrderByScannedAtAsc(ticket.getTicketId(), request.action().name())
                 .map(CheckInRecord::getScannedAt).orElse(null);
         return scanResponse(ticket, from, firstScan, false, true);
     }
     if (boarding && from == Ticket.Status.USED) {
         throw new ConflictException("Vé đã hoàn tất chuyến và không thể dùng để lên xe lại");
     }
     Ticket.Status target = target(from, request.action());
     if (boardingTrip != null && from != target) {
         if (boardingTrip.getStatus() == null || !BOARDING_STATUSES.contains(boardingTrip.getStatus())) {
             throw new ConflictException("Chỉ xác nhận lên xe khi chuyến đang đón khách hoặc đã khởi hành");
         }
         if (ticket.getBooking().getStatus() != Booking.Status.CONFIRMED) {
             throw new ConflictException("Đơn đặt vé phải được xác nhận và còn hiệu lực");
         }
     }

     ticket.setStatus(target);
     Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
     scans.save(CheckInRecord.builder().ticket(ticket).idempotencyKey(idempotencyKey)
             .action(request.action().name()).resultStatus(target.name()).deviceId(request.deviceId())
             .scannedAt(now).build());
     if (from != target) {
         events.save(event(ticket, request.action().name(), from, target, request.deviceId(), null));
         audit.record("ticket.scan", "Ticket", ticket.getTicketId().toString(), "action=" + request.action());
     }
     return scanResponse(ticket, target, now, false, false);
 }

 private TicketScanResponse replayScan(CheckInRecord record, TicketQrService.VerifiedQr qr, TicketScanRequest request) {
     Ticket ticket = record.getTicket();
     Schedule trip = ticket.getBooking().getSchedule();
     AdminDepotAccess.require(trip.getDepot());
     if (!record.getAction().equals(request.action().name()) || !Objects.equals(ticket.getTicketCode(), qr.ticketCode())
             || (request.action() == TicketScanRequest.Action.BOARD && !Objects.equals(trip.getScheduleId(), request.tripId()))) {
         throw new ConflictException("Lần quét trước thuộc vé, thao tác hoặc chuyến khác");
     }
     return scanResponse(ticket, Ticket.Status.valueOf(record.getResultStatus()), record.getScannedAt(), true, false);
 }

 @Transactional(readOnly = true)
 public List<TicketTripInfo> boardingTrips() {
     return schedules.findTicketBoardingTrips(BOARDING_STATUSES).stream().filter(t -> AdminDepotAccess.allows(t.getDepot())).map(this::tripInfo).toList();
 }

 @Transactional
 public TripTicketCompletionResponse completeTripTickets(Long tripId) {
     Schedule trip = lockTrip(tripId);
     if (trip.getStatus() != Schedule.Status.ARRIVED && trip.getStatus() != Schedule.Status.COMPLETED) {
         throw new ConflictException("Chỉ hoàn tất vé sau khi chuyến đã đến nơi");
     }

     List<Ticket> boarded = tickets.findByTripAndStatusForUpdate(tripId, Ticket.Status.BOARDED);
     for (Ticket ticket : boarded) {
         ticket.setStatus(Ticket.Status.USED);
         events.save(event(ticket, "USED", Ticket.Status.BOARDED, Ticket.Status.USED, null, "Hoàn tất theo chuyến"));
     }
     if (!boarded.isEmpty()) {
         audit.record("ticket.complete_trip", "Schedule", tripId.toString(), "count=" + boarded.size());
     }
     return new TripTicketCompletionResponse(tripId, boarded.size());
 }

 private Schedule lockTrip(Long tripId) {
     Schedule trip = schedules.findByIdForUpdate(tripId)
             .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến"));
     AdminDepotAccess.require(trip.getDepot());
     return trip;
 }

 @Transactional(readOnly=true)public List<ManifestPassengerResponse> manifest(Long tripId){
  Schedule trip=schedules.findById(tripId).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy chuyến"));
  AdminDepotAccess.require(trip.getDepot());
  return tickets.findManifestByTripId(tripId).stream().map(t->new ManifestPassengerResponse(t.getTicketCode(),t.getBooking().getBookingCode(),t.getBooking().getUser().getFullName(),t.getBooking().getUser().getPhone(),t.getSeat().getSeatNumber(),t.getStatus())).toList();}
 private Ticket.Status target(Ticket.Status current, TicketScanRequest.Action action) {
     return switch (action) {
         case CHECK_IN -> {
             if (current == Ticket.Status.CHECKED_IN) yield current;
             if (current != Ticket.Status.ISSUED && current != Ticket.Status.BOOKED) {
                 throw new ConflictException("Vé không thể xác nhận có mặt");
             }
             yield Ticket.Status.CHECKED_IN;
         }
         case BOARD -> {
             if (current != Ticket.Status.ISSUED && current != Ticket.Status.BOOKED && current != Ticket.Status.CHECKED_IN) {
                 throw new ConflictException("Vé không thể xác nhận lên xe");
             }
             yield Ticket.Status.BOARDED;
         }
         case USE -> {
             if (current == Ticket.Status.USED) yield current;
             if (current != Ticket.Status.BOARDED) {
                 throw new ConflictException("Chỉ có thể hoàn tất vé đã lên xe");
             }
             yield Ticket.Status.USED;
         }
     };
 }
 private TicketEvent event(Ticket t,String type,Ticket.Status from,Ticket.Status to,String device,String details){return TicketEvent.builder().ticket(t).eventType(type).fromStatus(from==null?null:from.name()).toStatus(to==null?null:to.name()).deviceId(device).details(details).occurredAt(Instant.now()).build();}
 private boolean canRotateQr(Ticket ticket, Schedule trip) {
     return ROTATABLE_TICKET_STATUSES.contains(ticket.getStatus())
             && ticket.getBooking().getStatus() == Booking.Status.CONFIRMED
             && !hasApprovedCancellation(ticket)
             && ROTATABLE_TRIP_STATUSES.contains(trip.getStatus())
             && trip.getArrivalTime() != null && trip.getArrivalTime().isAfter(LocalDateTime.now());
 }

 private boolean hasApprovedCancellation(Ticket ticket) {
     return refunds.existsByPaymentBookingBookingIdAndBookingCancellationTrueAndStatus(
             ticket.getBooking().getBookingId(), Refund.Status.APPROVED);
 }

 private TicketTripInfo tripInfo(Schedule trip) {
     Route route = trip.getRoute();
     Bus bus = trip.getBus();
     return new TicketTripInfo(trip.getScheduleId(), route == null ? null : route.getStartPoint() + " → " + route.getEndPoint(),
             bus == null ? null : bus.getLicensePlate(), trip.getDepartureTime(), trip.getBoardingGate());
 }

 private AdminTicketResponse response(Ticket ticket) {
     Booking booking = ticket.getBooking();
     Schedule trip = booking.getSchedule();
     return new AdminTicketResponse(ticket.getTicketId(), ticket.getTicketCode(), booking.getBookingId(), booking.getBookingCode(),
             trip.getScheduleId(), booking.getUser().getFullName(), booking.getUser().getPhone(), ticket.getSeat().getSeatNumber(),
             ticket.getPrice(), ticket.getStatus(), ticket.getIssuedAt(), ticket.getQrCode() != null, ticket.getVersion(),
             tripInfo(trip), canRotateQr(ticket, trip));
 }

 private TicketScanResponse scanResponse(Ticket ticket, Ticket.Status status, Instant at, boolean replayed, boolean alreadyBoarded) {
     Booking booking = ticket.getBooking();
     Schedule trip = booking.getSchedule();
     return new TicketScanResponse(ticket.getTicketCode(), status, booking.getUser().getFullName(),
             ticket.getSeat().getSeatNumber(), trip.getScheduleId(), at, replayed, tripInfo(trip), alreadyBoarded);
 }
 private String code(){return "TK-"+UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase();}private String nonce(){return UUID.randomUUID().toString().replace("-","");}
}
