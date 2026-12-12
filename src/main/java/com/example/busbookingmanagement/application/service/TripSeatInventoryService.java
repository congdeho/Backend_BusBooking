package com.example.busbookingmanagement.application.service;
import com.example.busbookingmanagement.application.dto.admin.*;import com.example.busbookingmanagement.application.exception.*;import com.example.busbookingmanagement.application.port.out.AuditPort;import com.example.busbookingmanagement.domain.model.*;import com.example.busbookingmanagement.infrastructure.persistence.repository.*;import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.*;import java.math.BigDecimal;import java.time.*;import java.util.*;
@Service @RequiredArgsConstructor
public class TripSeatInventoryService{
 private final TripSeatInventoryRepository inventory;private final SeatRepository seats;private final ScheduleRepository trips;private final SeatHoldRepository holds;private final AuditPort audit;
 @Transactional
 public void ensureInitialized(Long tripId) {
     initialize(lockTrip(tripId), false);
 }

 @Transactional
 public void prepareOpening(Long tripId) {
     Schedule trip = lockTrip(tripId);
     initialize(trip, true);
     releaseExpired(tripId);
     refreshAvailable(tripId);
     if (trip.getAvailableSeats() == null || trip.getAvailableSeats() <= 0) {
         throw new ConflictException("Xe chưa có sơ đồ ghế khả dụng để mở bán");
     }
 }

 private void initialize(Schedule trip, boolean opening) {
     Long tripId = trip.getScheduleId();
     var existing = inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(tripId);
     if (!existing.isEmpty()) {
         boolean wrongBus = existing.stream().anyMatch(row -> !trip.getBus().getBusId().equals(row.getSeat().getBus().getBusId()));
         if (!wrongBus) return;
         if (!opening || trip.getStatus() != Schedule.Status.DRAFT || existing.stream().anyMatch(row ->
                 row.getBooking() != null || row.getHoldToken() != null || row.getStatus() == TripSeatInventory.Status.BOOKED)
                 || holds.existsByInventoryInventoryIdIn(existing.stream().map(TripSeatInventory::getInventoryId).toList())) {
             throw new ConflictException("Tồn kho ghế không khớp xe đang gán. Cần xử lý dữ liệu ghế trước khi tiếp tục");
         }
         inventory.deleteAll(existing);
         inventory.flush();
     }
     List<TripSeatInventory> rows = seats.findAllSeatsByScheduleId(tripId).stream()
             .map(seat -> TripSeatInventory.builder().schedule(trip).seat(seat)
                     .status(physicalAvailability(seat)).priceSnapshot(price(trip)).build()).toList();
     if (opening && rows.stream().noneMatch(row -> row.getStatus() == TripSeatInventory.Status.AVAILABLE)) {
         throw new ConflictException("Xe chưa có sơ đồ ghế khả dụng để mở bán");
     }
     inventory.saveAll(rows);
     trip.setAvailableSeats((int) rows.stream().filter(row -> row.getStatus() == TripSeatInventory.Status.AVAILABLE).count());
     audit.record("trip.inventory.initialize", "Schedule", tripId.toString(), "seats=" + rows.size());
 }

 @Transactional
 public List<TripSeatInventoryResponse> adminList(Long tripId) {
     AdminDepotAccess.require(lockTrip(tripId).getDepot());
     return list(tripId);
 }

 @Transactional
 public List<TripSeatInventoryResponse> list(Long tripId) {
     Schedule trip = lockTrip(tripId);
     if (trip.getStatus() == Schedule.Status.DRAFT) {
         return seats.findByBusBusIdOrderBySeatNumber(trip.getBus().getBusId()).stream()
                 .map(seat -> new TripSeatInventoryResponse(null, tripId, seat.getSeatId(), seat.getSeatNumber(),
                         physicalAvailability(seat), price(trip), null, null, null)).toList();
     }
     if (trip.getStatus() == Schedule.Status.CANCELLED) {
         return inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(tripId).stream().map(this::response).toList();
     }
     releaseExpired(tripId);
     initialize(trip, false);
     refreshAvailable(tripId);
     return inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(tripId).stream().map(this::response).toList();
 }

 @Transactional
 public void releaseHoldsForCancellation(Long tripId) {
     lockTrip(tripId);
     var rows = inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(tripId);
     for (var row : rows) {
         if (row.getStatus() != TripSeatInventory.Status.HELD) continue;
         row.setStatus(physicalAvailability(row.getSeat()));
         row.setHoldToken(null);
         row.setHoldExpiresAt(null);
     }
     holds.findByInventoryScheduleScheduleIdAndReleasedFalse(tripId).forEach(hold -> hold.setReleased(true));
     if (!rows.isEmpty()) refreshAvailable(tripId);
 }

 private Schedule lockTrip(Long tripId) {
     return trips.findByIdForUpdate(tripId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến"));
 }

 private BigDecimal price(Schedule trip) {
     return BigDecimal.valueOf(trip.getRoute().getBasePrice() == null ? 0 : trip.getRoute().getBasePrice());
 }

 private TripSeatInventory.Status physicalAvailability(Seat seat) {
     return seat.getStatus() == Seat.Status.MAINTENANCE || seat.getStatus() == Seat.Status.RETIRED
             ? TripSeatInventory.Status.BLOCKED : TripSeatInventory.Status.AVAILABLE;
 }

 @Transactional public SeatHoldResponse hold(Long tripId,SeatHoldRequest request){Schedule trip = lockTrip(tripId);AdminDepotAccess.require(trip.getDepot());if(!Set.of(Schedule.Status.OPEN_FOR_SALE,Schedule.Status.SCHEDULED,Schedule.Status.BOARDING).contains(trip.getStatus()))throw new ConflictException("Chỉ giữ ghế trên chuyến đang mở bán hoặc đón khách");releaseExpired(tripId);initialize(trip,false);List<Long> ids=request.seatIds().stream().distinct().sorted().toList();List<TripSeatInventory> rows=inventory.lockByTripAndSeatIds(tripId,ids);if(rows.size()!=ids.size())throw new ResourceNotFoundException("Một hoặc nhiều ghế không thuộc chuyến");Instant now=Instant.now(),expires=now.plus(Duration.ofMinutes(request.minutes()==null?10:request.minutes()));for(var row:rows)if(row.getStatus()!=TripSeatInventory.Status.AVAILABLE)throw new ConflictException("Ghế "+row.getSeat().getSeatNumber()+" không còn trống");String token=UUID.randomUUID().toString();for(var row:rows){row.setStatus(TripSeatInventory.Status.HELD);row.setHoldToken(token);row.setHoldExpiresAt(expires);holds.save(SeatHold.builder().holdToken(token+":"+row.getSeat().getSeatId()).inventory(row).expiresAt(expires).released(false).build());}inventory.saveAll(rows);refreshAvailable(tripId);audit.record("trip.inventory.hold","Schedule",tripId.toString(),"seatCount="+rows.size());return new SeatHoldResponse(token,expires,rows.stream().map(this::response).toList());}
 @Transactional public void release(Long tripId,String token){AdminDepotAccess.require(lockTrip(tripId).getDepot());List<TripSeatInventory> rows=inventory.findByScheduleScheduleIdOrderBySeatSeatNumber(tripId).stream().filter(i->token.equals(i.getHoldToken())&&i.getStatus()==TripSeatInventory.Status.HELD).toList();if(rows.isEmpty())throw new ResourceNotFoundException("Không tìm thấy lượt giữ ghế");for(var r:rows){r.setStatus(physicalAvailability(r.getSeat()));r.setHoldToken(null);r.setHoldExpiresAt(null);}inventory.saveAll(rows);holds.findByInventoryScheduleScheduleIdAndHoldTokenStartingWithAndReleasedFalse(tripId,token+":").forEach(h->h.setReleased(true));refreshAvailable(tripId);audit.record("trip.inventory.release","Schedule",tripId.toString(),"seatCount="+rows.size());}
 @Transactional public void reserveForBooking(Long tripId,Collection<Long> seatIds,Booking booking){ensureInitialized(tripId);List<TripSeatInventory> rows=inventory.lockByTripAndSeatIds(tripId,new TreeSet<>(seatIds));if(rows.size()!=new HashSet<>(seatIds).size())throw new ConflictException("Ghế không thuộc chuyến");for(var r:rows)if(r.getStatus()!=TripSeatInventory.Status.AVAILABLE)throw new ConflictException("Ghế "+r.getSeat().getSeatNumber()+" đã được chọn");for(var r:rows){r.setStatus(TripSeatInventory.Status.BOOKED);r.setBooking(booking);}inventory.saveAll(rows);refreshAvailable(tripId);}
 @Transactional public void releaseBookingSeat(Long tripId,Long seatId,Long bookingId){lockTrip(tripId);List<TripSeatInventory> rows=inventory.lockByTripAndSeatIds(tripId,List.of(seatId));if(rows.size()!=1)throw new ResourceNotFoundException("Không tìm thấy tồn kho ghế");TripSeatInventory row=rows.get(0);if(row.getBooking()!=null&&row.getBooking().getBookingId().equals(bookingId)){row.setStatus(physicalAvailability(row.getSeat()));row.setBooking(null);inventory.save(row);refreshAvailable(tripId);}}
 @Transactional public void releaseBooking(Long tripId,Collection<Long> seatIds,Long bookingId){if(seatIds.isEmpty())return;lockTrip(tripId);List<TripSeatInventory> rows=inventory.lockByTripAndSeatIds(tripId,new TreeSet<>(seatIds));for(var row:rows)if(row.getBooking()!=null&&row.getBooking().getBookingId().equals(bookingId)){row.setStatus(physicalAvailability(row.getSeat()));row.setBooking(null);}inventory.saveAll(rows);refreshAvailable(tripId);}
 private void releaseExpired(Long tripId){inventory.releaseExpired(tripId,Instant.now());}
 private void refreshAvailable(Long tripId){trips.findById(tripId).ifPresent(t->{t.setAvailableSeats(Math.toIntExact(inventory.countByScheduleScheduleIdAndStatus(tripId,TripSeatInventory.Status.AVAILABLE)));trips.save(t);});}
 private TripSeatInventoryResponse response(TripSeatInventory i){return new TripSeatInventoryResponse(i.getInventoryId(),i.getSchedule().getScheduleId(),i.getSeat().getSeatId(),i.getSeat().getSeatNumber(),i.getStatus(),i.getPriceSnapshot(),i.getBooking()==null?null:i.getBooking().getBookingId(),i.getHoldExpiresAt(),i.getVersion());}
}
