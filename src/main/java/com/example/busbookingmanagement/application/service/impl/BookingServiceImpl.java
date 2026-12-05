package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.response.BookingResponse;
import com.example.busbookingmanagement.application.dto.request.BookingRequest;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.SeatRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BookingSeatRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ScheduleRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.TicketRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PaymentRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.InvoiceRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import com.example.busbookingmanagement.application.service.BookingService;
import com.example.busbookingmanagement.application.service.TripSeatInventoryService;
import com.example.busbookingmanagement.application.service.PriceCalculationService;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final ScheduleRepository scheduleRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final TripSeatInventoryService inventoryService;
    private final PriceCalculationService pricing;

    @Override
    public List<BookingResponse> getAll() {
        return bookingRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public BookingResponse getById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found"));
        assertOwner(booking.getUser());
        return mapToDTO(booking);
    }

    @Override
    @Transactional
    public BookingResponse create(BookingRequest request) {
        Booking booking = toEntity(request);
        Booking saved = bookingRepository.save(booking);
        if (request.getSeatIds() != null) reserveSeats(saved, request.getSeatIds());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public BookingResponse update(Long id, BookingRequest request) {
        Booking booking = lockBooking(id);
        assertEditable(booking);
        if (request.getStatus() != null && request.getStatus() != Booking.Status.PENDING) {
            throw new ConflictException("Dùng quy trình thanh toán hoặc hủy vé để đổi trạng thái booking");
        }
        if (request.getFinalAmount() != null || request.getTotalAmount() != null || request.getDiscountAmount() != null) {
            throw new ConflictException("Giá vé được tính tự động theo chuyến và số ghế");
        }
        return mapToDTO(booking);
    }

    private Booking toEntity(BookingRequest request) {
        if (request.getScheduleId() == null || request.getUserId() == null) {
            throw new IllegalArgumentException("userId and scheduleId are required");
        }

        User user = userRepository.findById(request.getUserId()).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng"));
        assertOwner(user);
        Schedule schedule = scheduleRepository.findByIdForUpdate(request.getScheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến"));
        assertSaleOpen(schedule);
        if (request.getPromotionId() != null) throw new ConflictException("Checkout online chưa áp dụng mã khuyến mãi");
        return Booking.builder()
                .user(user)
                .schedule(schedule)
                .bookingCode("BK-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(java.util.Locale.ROOT))
                .bookingDate(LocalDateTime.now())
                .status(Booking.Status.PENDING)
                .salesChannel(Booking.SalesChannel.WEB)
                .totalAmount(0d)
                .discountAmount(0d)
                .finalAmount(0d)
                .build();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Booking booking = lockBooking(id);
        Booking.Status currentStatus = booking.getStatus();
        if (currentStatus == Booking.Status.PENDING) assertEditable(booking);
        if (currentStatus == Booking.Status.COMPLETED || currentStatus == Booking.Status.CANCELLED || currentStatus == Booking.Status.EXPIRED) {
            throw new IllegalStateException("Booking cannot be cancelled in its current status");
        }

        if (currentStatus == Booking.Status.CONFIRMED) {
            LocalDateTime departureTime = booking.getSchedule() != null ? booking.getSchedule().getDepartureTime() : null;
            if (departureTime == null || !LocalDateTime.now().isBefore(departureTime.minusHours(24))) {
                throw new IllegalStateException("Vé chỉ có thể hủy trước giờ khởi hành ít nhất 24 giờ");
            }
        }
        List<Long> seatIds = bookingSeatRepository.findByBookingBookingId(id).stream().map(bs -> bs.getSeat().getSeatId()).toList();
        inventoryService.releaseBooking(booking.getSchedule().getScheduleId(), seatIds, id);
        if (currentStatus == Booking.Status.PENDING) {
            booking.setStatus(Booking.Status.EXPIRED);
            booking.setCancellationReason("Checkout chưa hoàn tất hoặc đã hết hạn");
        } else {
            booking.setStatus(Booking.Status.CANCELLED);
            booking.setCancellationReason("Khách hàng hủy vé trước giờ khởi hành");
        }
        bookingRepository.save(booking);
    }

    @Override
    public List<BookingResponse> getByUserId(Long userId) {
        assertOwner(userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng")));
        return bookingRepository.findByUserUserId(userId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void selectSeats(Long bookingId, List<Long> seatIds) {
        reserveSeats(lockBooking(bookingId), seatIds);
    }

    private void reserveSeats(Booking booking, List<Long> seatIds) {
        assertEditable(booking);
        assertSaleOpen(booking.getSchedule());
        if (seatIds == null || seatIds.isEmpty() || seatIds.stream().anyMatch(java.util.Objects::isNull)
                || new HashSet<>(seatIds).size() != seatIds.size()) {
            throw new IllegalArgumentException("Danh sách ghế không hợp lệ");
        }
        List<BookingSeat> previous = bookingSeatRepository.findByBookingBookingId(booking.getBookingId());
        if (!previous.isEmpty()) {
            if (previous.stream().map(item -> item.getSeat().getSeatId()).collect(Collectors.toSet()).equals(new HashSet<>(seatIds))) return;
            throw new ConflictException("Booking đã có ghế. Vui lòng kiểm tra lại lựa chọn");
        }
        List<Seat> seats = seatRepository.findAllById(seatIds);
        if (seats.size() != new java.util.HashSet<>(seatIds).size()) throw new IllegalStateException("One or more seats do not exist");
        inventoryService.reserveForBooking(booking.getSchedule().getScheduleId(), seatIds, booking);
        for (Seat seat : seats) {
            BookingSeat bs = BookingSeat.builder()
                    .booking(booking)
                    .seat(seat)
                    .build();
            bookingSeatRepository.save(bs);
        }
        priceSeats(booking, seats.size());
    }

    @Override
    @Transactional
    public void cancelSeat(Long bookingId, Long seatId) {
        Booking booking = lockBooking(bookingId);
        assertEditable(booking);
        List<BookingSeat> current = bookingSeatRepository.findByBookingBookingId(bookingId);
        BookingSeat entry = current.stream().filter(item -> item.getSeat().getSeatId().equals(seatId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ghế của booking"));
        inventoryService.releaseBookingSeat(booking.getSchedule().getScheduleId(), seatId, bookingId);
        bookingSeatRepository.delete(entry);
        priceSeats(booking, current.size() - 1);
    }

    private void priceSeats(Booking booking, int count) {
        Schedule trip = booking.getSchedule();
        Double basePrice = trip.getRoute().getBasePrice();
        int unitPrice = pricing.calculatePrice(basePrice == null ? null : basePrice.intValue(),
                null, trip.getBus().getBusType(), null).getComputedPrice();
        double total = (double) unitPrice * count;
        booking.setTotalAmount(total);
        booking.setDiscountAmount(0d);
        booking.setFinalAmount(total);
    }

    private Booking lockBooking(Long id) {
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy booking"));
        assertOwner(booking.getUser());
        return booking;
    }

    private void assertEditable(Booking booking) {
        if (booking.getStatus() != Booking.Status.PENDING
                || paymentRepository.existsByBookingBookingIdAndStatusAndMerchantReferenceIsNotNull(booking.getBookingId(), Payment.Status.PENDING)) {
            throw new ConflictException("Booking đang thanh toán hoặc không còn chờ thanh toán");
        }
    }

    private void assertSaleOpen(Schedule schedule) {
        if ((schedule.getStatus() != Schedule.Status.OPEN_FOR_SALE && schedule.getStatus() != Schedule.Status.SCHEDULED)
                || !schedule.getDepartureTime().isAfter(LocalDateTime.now())) {
            throw new ConflictException("Chuyến không còn mở bán");
        }
    }

    private void assertOwner(User user) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && (user.getEmail().equalsIgnoreCase(auth.getName())
                || auth.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_ADMIN")
                || role.getAuthority().equals("ROLE_SUPER_ADMIN")))) return;
        throw new AccessDeniedException("Bạn không có quyền truy cập booking này");
    }

    @Override
    @Transactional
    public BookingResponse createPendingBookingWithSeats(Booking booking, List<Long> seatIds) {
        // ensure seats exist and are available for the schedule
        Long scheduleId = booking.getSchedule() != null ? booking.getSchedule().getScheduleId() : null;
        if (scheduleId == null) throw new IllegalArgumentException("Schedule must be provided");

        List<Seat> seats = seatRepository.findSeatsForUpdateByIdsAndScheduleId(seatIds, scheduleId);
        if (seats.size() != seatIds.size()) {
            throw new IllegalStateException("One or more seats do not belong to the schedule or do not exist");
        }
        for (Seat s : seats) {
            if (s.getStatus() != Seat.Status.AVAILABLE) {
                throw new IllegalStateException("Seat " + s.getSeatNumber() + " is not available");
            }
        }

        // save booking (PENDING)
        booking.setStatus(Booking.Status.PENDING);
        Booking saved = bookingRepository.save(booking);
        inventoryService.reserveForBooking(scheduleId, seatIds, saved);

        // persist booking-seat associations (no change to seat.status yet)
        for (Seat s : seats) {
            BookingSeat bs = BookingSeat.builder()
                    .booking(saved)
                    .seat(s)
                    .build();
            bookingSeatRepository.save(bs);
        }

        return mapToDTO(saved);
    }

    @Override
    public com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse getBookingDetails(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found"));
        assertOwner(booking.getUser());

        // booking seats
        List<BookingSeat> bookingSeats = bookingSeatRepository.findByBookingBookingId(bookingId);

        // tickets
        List<Ticket> tickets = ticketRepository.findByBookingBookingId(bookingId);

        // payment (latest or any)
        java.util.Optional<Payment> paymentOpt = java.util.Optional.empty();
        try {
            paymentOpt = java.util.Optional.ofNullable(paymentRepository.findFirstByBookingBookingIdOrderByPaymentIdDesc(bookingId).orElse(null));
        } catch (Exception ignored) {}

        // invoice (try to find via payment)
        java.util.Optional<Invoice> invoiceOpt = java.util.Optional.empty();
        if (paymentOpt.isPresent()) {
            try {
                // extract paymentId into a local final variable so it can be used inside lambda
                final Long paymentId = paymentOpt.get().getPaymentId();
                invoiceOpt = invoiceRepository.findByPaymentPaymentId(paymentId);
            } catch (Exception ignored) {}
        }

        // map booking -> DTO
        com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.UserInfo userInfo = com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.UserInfo.builder()
                .userId(booking.getUser() != null ? booking.getUser().getUserId() : null)
                .fullName(booking.getUser() != null ? booking.getUser().getFullName() : null)
                .email(booking.getUser() != null ? booking.getUser().getEmail() : null)
                .phone(booking.getUser() != null ? booking.getUser().getPhone() : null)
                .build();

        com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.ScheduleInfo scheduleInfo = null;
        if (booking.getSchedule() != null) {
            String routeStr = null;
            if (booking.getSchedule().getRoute() != null) {
                routeStr = booking.getSchedule().getRoute().getStartPoint() + " - " + booking.getSchedule().getRoute().getEndPoint();
            }
            scheduleInfo = com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.ScheduleInfo.builder()
                    .scheduleId(booking.getSchedule().getScheduleId())
                    .route(routeStr)
                    .departureTime(booking.getSchedule().getDepartureTime())
                    .arrivalTime(booking.getSchedule().getArrivalTime())
                    .build();
        }

        List<com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.SeatInfo> seatInfos = bookingSeats.stream().map(bs ->
                com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.SeatInfo.builder()
                        .bookingSeatId(bs.getId())
                        .seatId(bs.getSeat() != null ? bs.getSeat().getSeatId() : null)
                        .seatNumber(bs.getSeat() != null ? bs.getSeat().getSeatNumber() : null)
                        .seatStatus(bs.getSeat() != null ? bs.getSeat().getStatus().name() : null)
                        .build()
        ).toList();

        List<com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.TicketInfo> ticketInfos = tickets.stream().map(t ->
                com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.TicketInfo.builder()
                        .ticketId(t.getTicketId())
                        .seatId(t.getSeat() != null ? t.getSeat().getSeatId() : null)
                        .seatNumber(t.getSeat() != null ? t.getSeat().getSeatNumber() : null)
                        .price(t.getPrice() != null ? new java.math.BigDecimal(t.getPrice().toString()) : null)
                        .qrCode(t.getQrCode())
                        .status(t.getStatus() != null ? t.getStatus().name() : null)
                        .build()
        ).toList();

        com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.PaymentInfo paymentInfo = null;
        if (paymentOpt.isPresent()) {
            Payment p = paymentOpt.get();
            paymentInfo = com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.PaymentInfo.builder()
                    .paymentId(p.getPaymentId())
                    .method(p.getMethod() != null ? p.getMethod().name() : null)
                    .amount(p.getAmount() == null ? null : p.getAmount().doubleValue())
                    .transactionId(p.getTransactionId())
                    .status(p.getStatus() != null ? p.getStatus().name() : null)
                    .paymentTime(p.getPaymentTime())
                    .build();
        }

        com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.InvoiceInfo invoiceInfo = null;
        if (invoiceOpt.isPresent()) {
            Invoice inv = invoiceOpt.get();
            invoiceInfo = com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.InvoiceInfo.builder()
                    .invoiceId(inv.getInvoiceId())
                    .invoiceNumber(inv.getInvoiceNumber())
                    .total(inv.getTotal() == null ? null : inv.getTotal().doubleValue())
                    .tax(inv.getTax() == null ? null : inv.getTax().doubleValue())
                    .issuedDate(inv.getIssuedDate())
                    .build();
        }

        com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.Meta meta = com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.Meta.builder()
                .numberOfSeats(seatInfos.size())
                .canPayAgain(booking.getStatus() == Booking.Status.PENDING && !bookingSeats.isEmpty()
                        && booking.getSchedule().getDepartureTime().isAfter(LocalDateTime.now()))
                .build();

        return com.example.busbookingmanagement.application.dto.response.BookingDetailsResponse.builder()
                .bookingId(booking.getBookingId())
                .status(booking.getStatus() != null ? booking.getStatus().name() : null)
                .bookingDate(booking.getBookingDate())
                .totalAmount(booking.getTotalAmount())
                .discountAmount(booking.getDiscountAmount())
                .finalAmount(booking.getFinalAmount())
                .user(userInfo)
                .schedule(scheduleInfo)
                .seats(seatInfos)
                .tickets(ticketInfos)
                .payment(paymentInfo)
                .invoice(invoiceInfo)
                .meta(meta)
                .build();
    }

    // Helper method: convert entity → DTO
    private BookingResponse mapToDTO(Booking booking) {
        String routeStr = null;
        if (booking.getSchedule() != null) {
            Schedule schedule = booking.getSchedule();
            Route route = schedule.getRoute();
            if (route != null) {
                String start = route.getStartPoint();
                String end = route.getEndPoint();
                routeStr = (start != null ? start : "") + (start != null && end != null ? " - " : "") + (end != null ? end : "");
            }
        }

        return BookingResponse.builder()
                .bookingId(booking.getBookingId())
                .bookingCode(booking.getBookingCode())
                .userName(booking.getUser() != null ? booking.getUser().getFullName() : null)
                .route(routeStr)
                .bookingDate(booking.getBookingDate())
                .departureTime(booking.getSchedule() != null ? booking.getSchedule().getDepartureTime() : null)
                .finalAmount(booking.getFinalAmount())
                .status(booking.getStatus() != null ? booking.getStatus().name() : null)
                .build();
    }
}
