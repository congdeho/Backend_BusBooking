package com.example.busbookingmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.busbookingmanagement.application.dto.admin.SeatHoldRequest;
import com.example.busbookingmanagement.application.dto.request.BookingRequest;
import com.example.busbookingmanagement.application.dto.request.VnPayCheckoutRequest;
import com.example.busbookingmanagement.application.service.BookingService;
import com.example.busbookingmanagement.application.service.PaymentService;
import com.example.busbookingmanagement.application.service.TripSeatInventoryService;
import com.example.busbookingmanagement.infrastructure.integration.payment.VnPayUtil;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import java.time.LocalDateTime;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.fasterxml.jackson.databind.JsonNode;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class BusBookingManagementApplicationTests {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Container
    static GenericContainer<?> mailpit = new GenericContainer<>("axllent/mailpit:latest").withExposedPorts(1025, 8025);

    private static final String TEST_TMN = "TESTCODE";
    private static final String TEST_SECRET = "test-only-signing-key";

    @DynamicPropertySource
    static void configureSandbox(DynamicPropertyRegistry properties) {
        properties.add("VNPAY_TMN_CODE", () -> TEST_TMN);
        properties.add("VNPAY_HASH_SECRET", () -> TEST_SECRET);
        properties.add("vnpay.return-confirms-payment", () -> true);
        properties.add("spring.mail.host", mailpit::getHost);
        properties.add("spring.mail.port", () -> mailpit.getMappedPort(1025));
        properties.add("spring.mail.properties.mail.smtp.auth", () -> false);
        properties.add("spring.mail.properties.mail.smtp.starttls.enable", () -> false);
        properties.add("spring.mail.properties.mail.smtp.starttls.required", () -> false);
    }

    @Autowired TripSeatInventoryService inventoryService;
    @Autowired RouteRepository routeRepository;
    @Autowired BusRepository busRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired ScheduleRepository scheduleRepository;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired BookingService bookings;
    @Autowired PaymentService payments;
    @Autowired TicketRepository tickets;

    @Test
    void contextLoads() {
    }

    @Test
    void onlyOneConcurrentHoldWinsForTheSameTripSeat() throws Exception {
        Route route=routeRepository.save(Route.builder().code("TEST-CONC").startPoint("A").endPoint("B").distanceKm(10d).basePrice(100000d).estimatedTime("1h").status(Route.Status.ACTIVE).versionNumber(1).build());
        Bus bus=busRepository.save(Bus.builder().licensePlate("TEST-"+System.nanoTime()).busType("TEST").totalSeats(1).status(BusStatus.ACTIVE).odometerKm(0L).build());
        Seat seat=seatRepository.save(Seat.builder().bus(bus).seatNumber("A1").status(Seat.Status.ACTIVE).build());
        Schedule trip=scheduleRepository.save(Schedule.builder().route(route).bus(bus).departureTime(LocalDateTime.now().plusDays(2)).arrivalTime(LocalDateTime.now().plusDays(2).plusHours(1)).availableSeats(1).status(Schedule.Status.OPEN_FOR_SALE).build());
        inventoryService.ensureInitialized(trip.getScheduleId());

        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch ready=new CountDownLatch(2),start=new CountDownLatch(1);AtomicInteger successes=new AtomicInteger();
        Callable<Void> task=()->{ready.countDown();start.await();try{inventoryService.hold(trip.getScheduleId(),new SeatHoldRequest(List.of(seat.getSeatId()),10));successes.incrementAndGet();}catch(RuntimeException ignored){}return null;};
        Future<Void> first=pool.submit(task),second=pool.submit(task);ready.await(5,TimeUnit.SECONDS);start.countDown();first.get(10,TimeUnit.SECONDS);second.get(10,TimeUnit.SECONDS);pool.shutdownNow();
        assertEquals(1,successes.get());
    }

    @Test
    void vnPayConfirmationIssuesOneQrTicketAndDeliversItsEmailToMailpit() {
        var booking = createCheckoutFixture();
        var response = payments.processVnPayIpn(callback(booking, "00", "00"));
        assertThat(response.responseCode()).isEqualTo("00");
        assertThat(payments.processVnPayIpn(callback(booking, "00", "00")).responseCode()).isEqualTo("02");
        assertThat(tickets.findByBookingBookingId(booking.bookingId())).singleElement().satisfies(ticket -> {
            assertThat(ticket.getQrCode()).isNotBlank();
            assertThat(ticket.getQrPayload()).startsWith(ticket.getTicketCode() + ".");
        });
        RestClient mailbox = RestClient.create("http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(8025));
        JsonNode messages = mailbox.get().uri("/api/v1/messages").retrieve().body(JsonNode.class).path("messages");
        int ticketEmails = 0;
        for (JsonNode summary : messages) {
            if (!summary.path("Subject").asText().equals("[BusBooking] Vé điện tử " + booking.bookingCode())) continue;
            ticketEmails++;
            JsonNode email = mailbox.get().uri("/api/v1/message/{id}", summary.path("ID").asText()).retrieve().body(JsonNode.class);
            assertThat(email.path("HTML").asText()).contains("cid:qrcode-1");
            assertThat(email.path("Attachments").toString()).contains("QR-1.png");
        }
        assertThat(ticketEmails).isEqualTo(1);
    }

    @Test
    void cancelledVnPayCheckoutReleasesItsSeatAndIssuesNoTicket() {
        var booking = createCheckoutFixture();
        assertThat(payments.processVnPayIpn(callback(booking, "24", "02")).responseCode()).isEqualTo("00");
        assertThat(inventoryService.list(booking.tripId())).singleElement()
                .satisfies(seat -> assertThat(seat.status()).isEqualTo(TripSeatInventory.Status.AVAILABLE));
        assertThat(tickets.findByBookingBookingId(booking.bookingId())).isEmpty();
    }

    @Test
    void localSandboxReturnCanConfirmBeforeIpn() {
        var booking = createCheckoutFixture();
        var params = callback(booking, "00", "00");

        var browserResult = payments.processVnPayReturn(params);

        assertThat(browserResult.status()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(browserResult.bookingId()).isEqualTo(booking.bookingId());
        assertThat(payments.processVnPayIpn(params).responseCode()).isEqualTo("02");
        assertThat(tickets.findByBookingBookingId(booking.bookingId())).hasSize(1);
    }

    private CheckoutFixture createCheckoutFixture() {
        String key = UUID.randomUUID().toString().substring(0, 8);
        User user = users.save(User.builder().email("booking-" + key + "@example.test").fullName("Demo QR")
                .password("unused-in-test").role(roles.findByRoleName("CUSTOMER").orElseThrow()).build());
        Route route = routeRepository.save(Route.builder().code("TEST-" + key).startPoint("Điểm A").endPoint("Điểm B")
                .distanceKm(10d).basePrice(100000d).estimatedTime("1h").status(Route.Status.ACTIVE).versionNumber(1).build());
        Bus bus = busRepository.save(Bus.builder().licensePlate("T-" + key).busType("TEST")
                .totalSeats(1).status(BusStatus.ACTIVE).odometerKm(0L).build());
        Seat seat = seatRepository.save(Seat.builder().bus(bus).seatNumber("A1").status(Seat.Status.ACTIVE).build());
        LocalDateTime departure = LocalDateTime.now().plusDays(2);
        Schedule trip = scheduleRepository.save(Schedule.builder().route(route).bus(bus)
                .departureTime(departure).arrivalTime(departure.plusHours(1))
                .availableSeats(1).status(Schedule.Status.OPEN_FOR_SALE).build());
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user.getEmail(), null, AuthorityUtils.createAuthorityList("ROLE_CUSTOMER")));
        try {
            var booking = bookings.create(BookingRequest.builder().userId(user.getUserId()).scheduleId(trip.getScheduleId())
                    .seatIds(List.of(seat.getSeatId())).build());
            var checkout = payments.createPaymentUrl(new VnPayCheckoutRequest(booking.getBookingId(), null, null), "127.0.0.1");
            assertThat(checkout.merchantReference()).matches("[A-Za-z0-9]{1,100}");
            var query = queryParameters(checkout.paymentUrl());
            assertThat(query)
                    .containsEntry("vnp_TxnRef", checkout.merchantReference())
                    .containsEntry("vnp_TmnCode", TEST_TMN)
                    .containsEntry("vnp_Amount", "10000000")
                    .containsEntry("vnp_Version", "2.1.0");
            assertThat(VnPayUtil.verifySecureHash(query, TEST_SECRET)).isTrue();
            return new CheckoutFixture(booking.getBookingId(), booking.getBookingCode(), trip.getScheduleId(), checkout.merchantReference());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private Map<String, String> callback(CheckoutFixture booking, String response, String state) {
        var params = Map.of("vnp_TmnCode", TEST_TMN, "vnp_TxnRef", booking.reference(),
                "vnp_Amount", "10000000", "vnp_ResponseCode", response, "vnp_TransactionStatus", state,
                "vnp_TransactionNo", "10000001");
        return queryParameters(VnPayUtil.buildVnpayUrl("https://example.test/pay", params, TEST_SECRET));
    }

    private Map<String, String> queryParameters(String url) {
        String query = URI.create(url).getRawQuery();
        Map<String, String> result = new HashMap<>();
        for (String field : query.split("&")) {
            String[] pair = field.split("=", 2);
            result.put(pair[0], URLDecoder.decode(pair[1], StandardCharsets.US_ASCII));
        }
        return result;
    }

    private record CheckoutFixture(Long bookingId, String bookingCode, Long tripId, String reference) {}

}
