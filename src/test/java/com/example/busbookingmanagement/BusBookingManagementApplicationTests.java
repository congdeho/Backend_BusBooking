package com.example.busbookingmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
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
import com.example.busbookingmanagement.application.service.TicketQrService;
import com.example.busbookingmanagement.application.service.TripSeatInventoryService;
import com.example.busbookingmanagement.infrastructure.integration.payment.VnPayUtil;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import java.time.LocalDateTime;
import java.time.Instant;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.fasterxml.jackson.databind.JsonNode;

@SpringBootTest
@AutoConfigureMockMvc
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
        properties.add("app.cors.allowed-origins", () -> "http://localhost:5173");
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
    @Autowired BookingRepository bookingRepository;
    @Autowired TicketQrService ticketQr;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    @Autowired DriverRepository drivers;
    @Autowired DepotRepository depots;
    @Autowired PaymentRepository paymentRows;

    @Test
    void dashboardFiltersPaymentDaysAndTripDepartureDaysInclusively() throws Exception {
        var inside = createCheckoutFixture(false);
        var outside = createCheckoutFixture(false);
        var day = LocalDateTime.parse("2032-02-29T00:00:00");
        moveDashboardTrip(inside.tripId(), day);
        moveDashboardTrip(outside.tripId(), day.plusDays(1));
        var booking = bookingRepository.findById(inside.bookingId()).orElseThrow();
        booking.setBookingDate(day);
        bookingRepository.save(booking);
        tickets.save(Ticket.builder().booking(booking)
                .seat(inventoryService.list(inside.tripId()).stream()
                        .map(seat -> seatRepository.getReferenceById(seat.seatId())).findFirst().orElseThrow())
                .price(100000d).issuedAt(Instant.parse("2032-02-28T17:00:00Z")).status(Ticket.Status.ISSUED).build());

        // VNPay stores UTC while the counter uses the local date.
        saveDashboardPayment(booking, Payment.Method.VNPAY, day.minusHours(7), 100000);
        saveDashboardPayment(booking, Payment.Method.CASH, day.plusHours(23), 20000);
        saveDashboardPayment(booking, Payment.Method.VNPAY, day.plusHours(17), 90000);

        String path = "/api/admin/v1/dashboard/";
        String range = "?fromDate=2032-02-29&toDate=2032-02-29";
        mvc.perform(get(path + "summary" + range).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(120000))
                .andExpect(jsonPath("$.totalBookings").value(1))
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.activeTrips").value(1));
        mvc.perform(get(path + "revenue?fromDate=2032-02-28&toDate=2032-02-29").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].transactions").value(0))
                .andExpect(jsonPath("$[1].date").value("2032-02-29"))
                .andExpect(jsonPath("$[1].transactions").value(2))
                .andExpect(jsonPath("$[1].amount").value(120000));
        mvc.perform(get(path + "occupancy" + range).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalSeats").value(1));
        mvc.perform(get(path + "trip-performance" + range).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].trips").value(1)).andExpect(jsonPath("$[0].totalSeats").value(1));
    }

    @Test
    void dashboardValidatesDatesAndKeepsAdminAuthorization() throws Exception {
        String path = "/api/admin/v1/dashboard/revenue";
        for (String invalid : List.of("?fromDate=2032-02-29", "?fromDate=2032-02-30&toDate=2032-03-02",
                "?fromDate=2032-03-02&toDate=2032-02-29", "?fromDate=2032-01-01&toDate=2032-04-01")) {
            mvc.perform(get(path + invalid).with(user("admin").roles("ADMIN")))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(path + "?days=7").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));
        String filtered = path + "?fromDate=2032-02-29&toDate=2032-02-29";
        mvc.perform(get(filtered)).andExpect(status().is4xxClientError());
        mvc.perform(get(filtered).with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
    }

    private void moveDashboardTrip(long tripId, LocalDateTime departure) {
        var trip = scheduleRepository.findById(tripId).orElseThrow();
        trip.setDepartureTime(departure);
        trip.setArrivalTime(departure.plusHours(1));
        scheduleRepository.save(trip);
    }

    private void saveDashboardPayment(Booking booking, Payment.Method method, LocalDateTime at, long amount) {
        paymentRows.save(Payment.builder().booking(booking).method(method).paymentTime(at)
                .amount(java.math.BigDecimal.valueOf(amount)).status(Payment.Status.SUCCESS).build());
    }

    @Test
    void adminWebCanSendItsTraceAndIdempotencyHeaders() throws Exception {
        mvc.perform(options("/api/admin/v1/tickets/scan")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type,x-trace-id,idempotency-key"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsStringIgnoringCase("x-trace-id"),
                        org.hamcrest.Matchers.containsStringIgnoringCase("idempotency-key"))));
    }

    @Test
    void boardsIssuedTicketInOneScanAndReplaysTheSameRequest() throws Exception {
        Schedule trip = createTicketTrip(Schedule.Status.BOARDING);
        Schedule wrongTrip = createTicketTrip(Schedule.Status.BOARDING);
        Ticket ticket = addTripTicket(trip, "A01", Ticket.Status.ISSUED);
        Ticket secondSeat = addSeatTicket(ticket.getBooking(), trip.getBus(), "A02", Ticket.Status.ISSUED);
        String qrPayload = generateTicketQr(ticket);
        String secondQr = generateTicketQr(secondSeat);
        String key = UUID.randomUUID().toString();

        scanTicket(qrPayload, null, key).andExpect(status().isBadRequest());
        scanTicket(qrPayload, wrongTrip.getScheduleId(), key)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(trip.getBus().getLicensePlate())));
        assertThat(tickets.findById(ticket.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.ISSUED);

        JsonNode firstScan = response(scanTicket(qrPayload, trip.getScheduleId(), key)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOARDED"))
                .andExpect(jsonPath("$.alreadyBoarded").value(false))
                .andExpect(jsonPath("$.trip.licensePlate").value(trip.getBus().getLicensePlate())));
        scanTicket(qrPayload, wrongTrip.getScheduleId(), key).andExpect(status().isConflict());
        scanTicket(secondQr, trip.getScheduleId(), key).andExpect(status().isConflict());
        scanTicket(qrPayload, trip.getScheduleId(), key).andExpect(status().isOk()).andExpect(jsonPath("$.replayed").value(true));
        JsonNode duplicate = response(scanTicket(qrPayload, trip.getScheduleId(), UUID.randomUUID().toString())
                .andExpect(status().isOk()).andExpect(jsonPath("$.alreadyBoarded").value(true))
                .andExpect(jsonPath("$.replayed").value(false)));
        assertThat(duplicate.path("scannedAt")).isEqualTo(firstScan.path("scannedAt"));

        String detailsPath = "/api/bookings/" + ticket.getBooking().getBookingId() + "/details";
        var owner = user(ticket.getBooking().getUser().getEmail()).roles("CUSTOMER");
        JsonNode details = response(mvc.perform(get(detailsPath).with(owner)).andExpect(status().isOk()));
        assertThat(details.path("status").asText()).isEqualTo("CONFIRMED");
        assertThat(details.path("schedule").path("status").asText()).isEqualTo("BOARDING");
        assertThat(details.path("tickets").size()).isEqualTo(2);
        for (JsonNode info : details.path("tickets")) {
            if (info.path("seatNumber").asText().equals("A01")) {
                assertThat(info.path("status").asText()).isEqualTo("BOARDED");
                assertThat(info.path("qrCode").isNull()).isTrue();
                assertThat(info.path("boardedAt")).isEqualTo(duplicate.path("scannedAt"));
            } else {
                assertThat(info.path("status").asText()).isEqualTo("ISSUED");
                assertThat(info.path("qrCode").asText()).isNotBlank();
            }
        }

        assertThat(tickets.findById(ticket.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.BOARDED);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ticket_events WHERE ticket_id = ? AND event_type = 'BOARD'",
                Integer.class, ticket.getTicketId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM check_in_records WHERE ticket_id = ? AND action = 'BOARD'",
                Integer.class, ticket.getTicketId())).isEqualTo(1);
        scanTicket(secondQr, trip.getScheduleId(), UUID.randomUUID().toString()).andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyBoarded").value(false));

        jdbc.update("UPDATE schedules SET status='ARRIVED' WHERE schedule_id=?", trip.getScheduleId());
        postAdmin("/api/admin/v1/tickets/trips/" + trip.getScheduleId() + "/complete", "{}").andExpect(status().isOk());
        scanTicket(qrPayload, trip.getScheduleId(), UUID.randomUUID().toString()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("đã hoàn tất chuyến")));
    }

    @Test
    void boardingOptionsShowBusAndQrRotationStopsAfterBoarding() throws Exception {
        Schedule trip = createTicketTrip(Schedule.Status.BOARDING);
        Ticket ticket = addTripTicket(trip, "A01", Ticket.Status.ISSUED);
        String oldQr = generateTicketQr(ticket);
        String optionsPath = "/api/admin/v1/tickets/boarding-trips";

        mvc.perform(get(optionsPath).with(user("dispatcher").roles("DISPATCHER"))).andExpect(status().isForbidden());
        mvc.perform(get(optionsPath).with(user("dispatcher").authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"),
                        new SimpleGrantedAuthority("ticket.scan"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tripId == " + trip.getScheduleId() + ")].licensePlate")
                        .value(org.hamcrest.Matchers.hasItem(trip.getBus().getLicensePlate())));

        String reissuePath = "/api/admin/v1/tickets/{id}/reissue";
        mvc.perform(post(reissuePath, ticket.getTicketId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ISSUED"));
        String newQr = tickets.findById(ticket.getTicketId()).orElseThrow().getQrPayload();
        assertThat(newQr).isNotEqualTo(oldQr);
        scanTicket(oldQr, trip.getScheduleId(), UUID.randomUUID().toString()).andExpect(status().isConflict());
        scanTicket(newQr, trip.getScheduleId(), UUID.randomUUID().toString()).andExpect(status().isOk());
        mvc.perform(post(reissuePath, ticket.getTicketId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
        assertThat(tickets.findById(ticket.getTicketId()).orElseThrow().getQrPayload()).isEqualTo(newQr);
    }

    private String generateTicketQr(Ticket ticket) {
        return new TransactionTemplate(transactions).execute(ignored ->
                ticketQr.generateAndSaveQrForTicket(ticket.getTicketId(), null).orElseThrow().getQrPayload());
    }

    private ResultActions scanTicket(String qrPayload, Long tripId, String key) throws Exception {
        return mvc.perform(post("/api/admin/v1/tickets/scan")
                .with(user("dispatcher").authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"),
                        new SimpleGrantedAuthority("ticket.scan")))
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"qrPayload":"%s","action":"BOARD","tripId":%s}
                        """.formatted(qrPayload, tripId)));
    }

    @Test
    void completesOnlyBoardedTicketsOnTheSelectedArrivedTrip() throws Exception {
        Schedule trip = createTicketTrip(Schedule.Status.DEPARTED);
        Ticket boarded = addTripTicket(trip, "A01", Ticket.Status.BOARDED);
        Ticket secondBoarded = addTripTicket(trip, "A02", Ticket.Status.BOARDED);
        Ticket issued = addTripTicket(trip, "A03", Ticket.Status.ISSUED);
        Ticket checkedIn = addTripTicket(trip, "A04", Ticket.Status.CHECKED_IN);
        Ticket otherTrip = addTripTicket(createTicketTrip(Schedule.Status.ARRIVED), "A01", Ticket.Status.BOARDED);
        String path = "/api/admin/v1/tickets/trips/{tripId}/complete";
        var dispatcher = user("dispatcher").authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"),
                new SimpleGrantedAuthority("ticket.scan"));

        mvc.perform(post(path, trip.getScheduleId())).andExpect(status().is4xxClientError());
        mvc.perform(post(path, trip.getScheduleId()).with(user("customer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(post(path, trip.getScheduleId()).with(user("dispatcher").roles("DISPATCHER")))
                .andExpect(status().isForbidden());
        mvc.perform(post(path, Long.MAX_VALUE).with(dispatcher)).andExpect(status().isNotFound());
        mvc.perform(post(path, trip.getScheduleId()).with(dispatcher)).andExpect(status().isConflict());
        assertThat(tickets.findById(boarded.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.BOARDED);

        trip.setStatus(Schedule.Status.ARRIVED);
        scheduleRepository.save(trip);
        mvc.perform(post(path, trip.getScheduleId()).with(dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(trip.getScheduleId().intValue()))
                .andExpect(jsonPath("$.completedTickets").value(2));
        mvc.perform(post(path, trip.getScheduleId()).with(dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedTickets").value(0));

        assertThat(tickets.findAllById(List.of(boarded.getTicketId(), secondBoarded.getTicketId())))
                .extracting(Ticket::getStatus).containsExactly(Ticket.Status.USED, Ticket.Status.USED);
        assertThat(tickets.findById(issued.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.ISSUED);
        assertThat(tickets.findById(checkedIn.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.CHECKED_IN);
        assertThat(tickets.findById(otherTrip.getTicketId()).orElseThrow().getStatus()).isEqualTo(Ticket.Status.BOARDED);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM ticket_events
                WHERE ticket_id IN (?, ?) AND event_type = 'USED' AND from_status = 'BOARDED' AND to_status = 'USED'
                """, Integer.class, boarded.getTicketId(), secondBoarded.getTicketId())).isEqualTo(2);
    }

    private Schedule createTicketTrip(Schedule.Status status) {
        String key = UUID.randomUUID().toString().substring(0, 8);
        Route route = routeRepository.save(Route.builder().code("TICKET-" + key).startPoint("Điểm A").endPoint("Điểm B")
                .basePrice(100000d).status(Route.Status.ACTIVE).versionNumber(1).build());
        Bus bus = busRepository.save(Bus.builder().licensePlate("T-" + key).busType("TEST")
                .totalSeats(4).status(BusStatus.ACTIVE).odometerKm(0L).build());
        LocalDateTime departure = LocalDateTime.now().plusHours(1);
        return scheduleRepository.save(Schedule.builder().route(route).bus(bus).departureTime(departure)
                .arrivalTime(departure.plusHours(3)).availableSeats(0).status(status).build());
    }

    private Ticket addTripTicket(Schedule trip, String seatNumber, Ticket.Status status) {
        String key = UUID.randomUUID().toString().substring(0, 8);
        User passenger = users.save(User.builder().email("ticket-" + key + "@example.test").fullName("Hành khách test")
                .password("unused-in-test").role(roles.findByRoleName("CUSTOMER").orElseThrow()).build());
        Booking booking = bookingRepository.save(Booking.builder().bookingCode("BK-" + key).user(passenger)
                .schedule(trip).bookingDate(LocalDateTime.now()).status(Booking.Status.CONFIRMED)
                .totalAmount(100000d).discountAmount(0d).finalAmount(100000d).build());
        return addSeatTicket(booking, trip.getBus(), seatNumber, status);
    }

    private Ticket addSeatTicket(Booking booking, Bus bus, String seatNumber, Ticket.Status status) {
        Seat seat = seatRepository.save(Seat.builder().bus(bus).seatNumber(seatNumber)
                .status(Seat.Status.ACTIVE).build());
        return tickets.save(Ticket.builder().ticketCode("TK-" + UUID.randomUUID()).booking(booking).seat(seat)
                .price(100000d).issuedAt(Instant.now()).status(status).build());
    }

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

    @Test
    void newFleetSeatLayoutsFollowTheVehicleWhenDraftTripChangesBus() throws Exception {
        Long firstBus = createAdminFleetBus(2);
        Long secondBus = createAdminFleetBus(3);
        assertThat(seatRepository.findByBusBusIdOrderBySeatNumber(firstBus)).extracting(Seat::getSeatNumber)
                .containsExactly("A01", "A02");
        assertThat(seatRepository.findByBusBusIdOrderBySeatNumber(secondBus)).extracting(Seat::getSeatNumber)
                .containsExactly("A01", "A02", "A03");

        Schedule fixture = createTicketTrip(Schedule.Status.DRAFT);
        String draft = adminTripBody(fixture, firstBus);
        long tripId = response(postAdmin("/api/admin/v1/trips", draft).andExpect(status().isOk())).path("tripId").asLong();
        String tripPath = "/api/admin/v1/trips/" + tripId;
        mvc.perform(get(tripPath + "/seat-inventory").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM trip_seat_inventory WHERE schedule_id = ?", Integer.class, tripId))
                .isZero();

        mvc.perform(put(tripPath).with(user("admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content(adminTripBody(fixture, secondBus))).andExpect(status().isOk());
        Driver driver = drivers.save(Driver.builder().fullName("Tài xế kiểm thử").licenseNumber("DL-" + UUID.randomUUID())
                .licenseClass("E").licenseExpiry(java.time.LocalDate.now().plusYears(1)).status(Driver.Status.ACTIVE).build());
        postAdmin(tripPath + "/crew", "{\"driverId\":" + driver.getDriverId() + ",\"role\":\"PRIMARY_DRIVER\"}").andExpect(status().isOk());
        postAdmin(tripPath + "/status", "{\"status\":\"OPEN_FOR_SALE\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.availableSeats").value(3));
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT s.bus_id FROM trip_seat_inventory i
                JOIN seats s ON s.seat_id = i.seat_id WHERE i.schedule_id = ?
                """, Long.class, tripId)).containsExactly(secondBus);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM trip_seat_inventory WHERE schedule_id = ?",
                Integer.class, tripId)).isEqualTo(3);
    }

    @Test
    void cancelTripRequiresResolvedOrdersAndPaidCancellationReturnsSeatsAndVoidsQr() throws Exception {
        var fixture = createCheckoutFixture();
        String tripPath = "/api/admin/v1/trips/" + fixture.tripId();
        String cancelTrip = "{\"status\":\"CANCELLED\",\"reason\":\"Kiểm thử hủy chuyến\"}";
        String cancelOrder = "{\"reason\":\"Kiểm thử hủy đơn\"}";
        String bookingPath = "/api/admin/v1/bookings/" + fixture.bookingId() + "/cancel";
        mvc.perform(get(tripPath + "/cancellation-impact").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activeBookings").value(1));
        postAdmin(tripPath + "/status", cancelTrip).andExpect(status().isConflict());
        postAdmin(bookingPath, cancelOrder).andExpect(status().isConflict());
        assertThat(inventoryService.list(fixture.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.BOOKED);

        assertThat(payments.processVnPayIpn(callback(fixture, "00", "00")).responseCode()).isEqualTo("00");
        postAdmin(bookingPath, cancelOrder).andExpect(status().isConflict());
        Payment payment = paymentRows.findByMerchantReference(fixture.reference()).orElseThrow();
        long refundId = response(postAdmin("/api/admin/v1/finance/refunds",
                "{\"paymentId\":" + payment.getPaymentId() + ",\"amount\":100000,\"reason\":\"Hủy chuyến\"}")
                .andExpect(status().isOk())).path("id").asLong();
        for (String next : List.of("APPROVED", "COMPLETED")) {
            postAdmin("/api/admin/v1/finance/refunds/" + refundId + "/status",
                    "{\"status\":\"" + next + "\",\"note\":\"Xác nhận thử\"}").andExpect(status().isOk());
        }
        postAdmin(bookingPath, cancelOrder).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        postAdmin(bookingPath, cancelOrder).andExpect(status().isOk());
        assertThat(tickets.findByBookingBookingId(fixture.bookingId())).singleElement().satisfies(ticket -> {
            assertThat(ticket.getStatus()).isEqualTo(Ticket.Status.CANCELLED);
            assertThat(ticket.getQrPayload()).isNull();
        });
        assertThat(inventoryService.list(fixture.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.AVAILABLE);
        assertThat(paymentRows.findById(payment.getPaymentId()).orElseThrow().getStatus()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking_history WHERE booking_id=? AND to_status='CANCELLED'",
                Integer.class, fixture.bookingId())).isEqualTo(1);
        postAdmin(tripPath + "/status", cancelTrip).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void signedCallbackOnLegacyCancelledTripLeavesPaymentPendingAndIssuesNoTicket() {
        var fixture = createCheckoutFixture();
        jdbc.update("UPDATE schedules SET status='CANCELLED' WHERE schedule_id=?", fixture.tripId());
        var payload = callback(fixture, "00", "00");
        assertThat(payments.processVnPayIpn(payload).responseCode()).isEqualTo("99");
        assertThat(payments.processVnPayReturn(payload).status()).isEqualTo(Payment.Status.PENDING);
        assertThat(tickets.findByBookingBookingId(fixture.bookingId())).isEmpty();
        assertThat(bookingRepository.findById(fixture.bookingId()).orElseThrow().getStatus()).isEqualTo(Booking.Status.PENDING);
    }

    @Test
    void customerRequestsVnpayRefundAndFinanceCompletionCancelsBookingExactlyOnce() throws Exception {
        var fixture = createCheckoutFixture();
        assertThat(payments.processVnPayIpn(callback(fixture, "00", "00")).responseCode()).isEqualTo("00");
        String path = "/api/bookings/" + fixture.bookingId();
        String requestPath = path + "/cancellation-request";
        String reason = "{\"reason\":\"Khách đổi lịch\"}";
        var owner = user(fixture.email()).roles("CUSTOMER");
        mvc.perform(post(requestPath).contentType(MediaType.APPLICATION_JSON).content(reason))
                .andExpect(status().isForbidden());
        mvc.perform(post(requestPath).with(user("other@example.test").roles("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(reason)).andExpect(status().isForbidden());
        mvc.perform(get(path + "/details").with(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.canRequestCancellation").value(true));

        ExecutorService requests = Executors.newFixedThreadPool(2);
        long refundId;
        try {
            CountDownLatch start = new CountDownLatch(1);
            Callable<Long> submit = () -> {
                start.await();
                return response(mvc.perform(post(requestPath).with(user(fixture.email()).roles("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(reason)).andExpect(status().isOk())
                        .andExpect(jsonPath("$.status").value("REQUESTED"))
                        .andExpect(jsonPath("$.amount").value(100000))).path("id").asLong();
            };
            Future<Long> first = requests.submit(submit);
            Future<Long> duplicate = requests.submit(submit);
            start.countDown();
            refundId = first.get(10, TimeUnit.SECONDS);
            assertThat(duplicate.get(10, TimeUnit.SECONDS)).isEqualTo(refundId);
        } finally {
            requests.shutdownNow();
        }
        String refundPath = "/api/admin/v1/finance/refunds/" + refundId + "/status";
        String approve = "{\"status\":\"APPROVED\",\"note\":\"Đã đối chiếu VNPay\"}";
        String complete = "{\"status\":\"COMPLETED\",\"note\":\"Đã hoàn đủ 100.000 đồng\"}";
        mvc.perform(post(refundPath).with(owner).contentType(MediaType.APPLICATION_JSON).content(approve))
                .andExpect(status().isForbidden());
        postAdmin(refundPath, complete).andExpect(status().isConflict());
        postAdmin(refundPath, approve).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.bookingCancellation").value(true));
        Ticket held = tickets.findByBookingBookingId(fixture.bookingId()).get(0);
        assertThat(held.getStatus()).isEqualTo(Ticket.Status.ISSUED);
        assertThat(inventoryService.list(fixture.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.BOOKED);
        mvc.perform(get(path + "/details").with(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationRequest.status").value("APPROVED"))
                .andExpect(jsonPath("$.tickets[0].qrCode").isEmpty());
        jdbc.update("UPDATE schedules SET status='BOARDING' WHERE schedule_id=?", fixture.tripId());
        scanTicket(held.getQrPayload(), fixture.tripId(), UUID.randomUUID().toString()).andExpect(status().isConflict());

        jdbc.update("UPDATE schedules SET status='DEPARTED' WHERE schedule_id=?", fixture.tripId());
        postAdmin(refundPath, complete).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        postAdmin(refundPath, complete).andExpect(status().isOk());
        mvc.perform(get(path + "/details").with(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationRequest.status").value("COMPLETED"));
        assertThat(tickets.findById(held.getTicketId()).orElseThrow().getQrPayload()).isNull();
        assertThat(inventoryService.list(fixture.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.AVAILABLE);
        assertThat(paymentRows.findByMerchantReference(fixture.reference()).orElseThrow().getStatus()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking_history WHERE booking_id=? AND to_status='CANCELLED'",
                Integer.class, fixture.bookingId())).isEqualTo(1);
    }

    @Test
    void customerCanSeeRejectionAndRequestCutoffWithoutLosingThePaidTicket() throws Exception {
        var fixture = createCheckoutFixture();
        assertThat(payments.processVnPayIpn(callback(fixture, "00", "00")).responseCode()).isEqualTo("00");
        String path = "/api/bookings/" + fixture.bookingId();
        var owner = user(fixture.email()).roles("CUSTOMER");
        String reason = "{\"reason\":\"Kiểm thử từ chối\"}";
        long refundId = response(mvc.perform(post(path + "/cancellation-request").with(owner)
                .contentType(MediaType.APPLICATION_JSON).content(reason)).andExpect(status().isOk())).path("id").asLong();
        postAdmin("/api/admin/v1/finance/refunds/" + refundId + "/status",
                "{\"status\":\"REJECTED\",\"note\":\"Cần kiểm tra với nhà xe\"}").andExpect(status().isOk());
        mvc.perform(get(path + "/details").with(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.cancellationRequest.rejectionNote").value("Cần kiểm tra với nhà xe"))
                .andExpect(jsonPath("$.tickets[0].qrCode").isNotEmpty());
        jdbc.update("UPDATE schedules SET departure_time=? WHERE schedule_id=?", LocalDateTime.now().plusHours(12), fixture.tripId());
        mvc.perform(post(path + "/cancellation-request").with(owner).contentType(MediaType.APPLICATION_JSON).content(reason))
                .andExpect(status().isConflict());
        mvc.perform(get(path + "/details").with(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.canRequestCancellation").value(false));
    }

    @Test
    void legacyDeleteOnlyAbandonsCheckoutWithoutAnActiveOrSuccessfulPayment() throws Exception {
        var initiated = createCheckoutFixture();
        var owner = user(initiated.email()).roles("CUSTOMER");
        String path = "/api/bookings/" + initiated.bookingId();
        mvc.perform(delete(path).with(owner)).andExpect(status().isConflict());
        assertThat(payments.processVnPayIpn(callback(initiated, "00", "00")).responseCode()).isEqualTo("00");
        mvc.perform(delete(path).with(owner)).andExpect(status().isConflict());
        assertThat(tickets.findByBookingBookingId(initiated.bookingId()).get(0).getStatus()).isEqualTo(Ticket.Status.ISSUED);
        assertThat(inventoryService.list(initiated.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.BOOKED);

        var abandoned = createCheckoutFixture(false);
        String abandonedPath = "/api/bookings/" + abandoned.bookingId();
        var abandonedOwner = user(abandoned.email()).roles("CUSTOMER");
        mvc.perform(delete(abandonedPath).with(abandonedOwner)).andExpect(status().isNoContent());
        mvc.perform(delete(abandonedPath).with(abandonedOwner)).andExpect(status().isNoContent());
        assertThat(bookingRepository.findById(abandoned.bookingId()).orElseThrow().getStatus()).isEqualTo(Booking.Status.EXPIRED);
        assertThat(inventoryService.list(abandoned.tripId()).get(0).status()).isEqualTo(TripSeatInventory.Status.AVAILABLE);
    }

    @Test
    void employeePermissionsAreNarrowAndCustomRoleIsScopedToItsDepot() throws Exception {
        for (String role : List.of("CASHIER", "DISPATCHER", "CUSTOMER_SUPPORT")) {
            var permissionCodes = jdbc.queryForList("""
                    SELECT p.code FROM permissions p JOIN role_permissions rp ON rp.permission_id=p.permission_id
                    JOIN roles r ON r.role_id=rp.role_id WHERE r.role_name=?
                    """, String.class, role);
            assertThat(permissionCodes).doesNotContain("rbac.manage", "ticket.refund", "finance.refund");
        }
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM permissions p JOIN role_permissions rp ON rp.permission_id=p.permission_id
                JOIN roles r ON r.role_id=rp.role_id WHERE r.role_name='CUSTOMER_SUPPORT' AND p.code='support.manage'
                """, Integer.class)).isEqualTo(1);

        String key = UUID.randomUUID().toString().substring(0, 8);
        Depot home = testDepot("MAIN-" + key);
        Depot other = testDepot("OTHER-" + key);
        Schedule visible = createTicketTrip(Schedule.Status.OPEN_FOR_SALE);
        Schedule hidden = createTicketTrip(Schedule.Status.OPEN_FOR_SALE);
        jdbc.update("UPDATE schedules SET depot_id=? WHERE schedule_id=?", home.getDepotId(), visible.getScheduleId());
        jdbc.update("UPDATE schedules SET depot_id=? WHERE schedule_id=?", other.getDepotId(), hidden.getScheduleId());
        long roleId = response(postAdmin("/api/admin/v1/rbac/roles", json.writeValueAsString(Map.of(
                "roleName", "DEPOT_TEST_" + key.toUpperCase(), "description", "Test role",
                "permissionCodes", List.of("trip.read", "trip.update", "trip.inventory.read"))))
                .andExpect(status().isCreated())).path("roleId").asLong();
        String email = key + "@example.test";
        postAdmin("/api/admin/v1/rbac/staff", json.writeValueAsString(Map.of(
                "fullName", "Nhân viên kiểm thử", "email", email, "password", "demo-test-123",
                "employeeCode", "STAFF-" + key, "roleIds", List.of(roleId), "depotIds", List.of(home.getDepotId()))))
                .andExpect(status().isCreated());
        String bearer = login(email, "demo-test-123");
        mvc.perform(get("/api/admin/v1/session").header("Authorization", bearer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/v1/trips").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tripId").value(visible.getScheduleId()));
        mvc.perform(get("/api/admin/v1/trips/{id}/seat-inventory", hidden.getScheduleId()).header("Authorization", bearer))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/v1/trips/{id}/status", visible.getScheduleId()).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\",\"reason\":\"Cần quyền hủy\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/v1/trips/{id}/status", visible.getScheduleId()).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOARDING\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/users").header("Authorization", bearer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    private Depot testDepot(String code) {
        return depots.save(Depot.builder().code(code).name(code).type(Depot.Type.TERMINAL)
                .address("Địa chỉ thử").status(Depot.Status.ACTIVE).capacity(20).build());
    }

    private Long createAdminFleetBus(int seats) throws Exception {
        return response(postAdmin("/api/admin/v1/fleet/buses", json.writeValueAsString(Map.of(
                "licensePlate","F-" + UUID.randomUUID().toString().substring(0,8), "busType","Limousine",
                "totalSeats",seats,"status","ACTIVE"))).andExpect(status().isOk())).path("busId").asLong();
    }

    private String adminTripBody(Schedule fixture, Long busId) throws Exception {
        return json.writeValueAsString(Map.of("routeId", fixture.getRoute().getRouteId(), "busId", busId,
                "departureTime", fixture.getDepartureTime().toString(), "arrivalTime", fixture.getArrivalTime().toString()));
    }

    private ResultActions postAdmin(String path, String body) throws Exception {
        return mvc.perform(post(path).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode response(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private String login(String email, String password) throws Exception {
        return "Bearer " + response(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())).path("token").asText();
    }

    private CheckoutFixture createCheckoutFixture() {
        return createCheckoutFixture(true);
    }

    private CheckoutFixture createCheckoutFixture(boolean initializeCheckout) {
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
            if (!initializeCheckout) {
                return new CheckoutFixture(booking.getBookingId(), booking.getBookingCode(), trip.getScheduleId(), null, user.getEmail());
            }
            var checkout = payments.createPaymentUrl(new VnPayCheckoutRequest(booking.getBookingId(), null, null), "127.0.0.1");
            assertThat(checkout.merchantReference()).matches("[A-Za-z0-9]{1,100}");
            var query = queryParameters(checkout.paymentUrl());
            assertThat(query)
                    .containsEntry("vnp_TxnRef", checkout.merchantReference())
                    .containsEntry("vnp_TmnCode", TEST_TMN)
                    .containsEntry("vnp_Amount", "10000000")
                    .containsEntry("vnp_Version", "2.1.0");
            assertThat(VnPayUtil.verifySecureHash(query, TEST_SECRET)).isTrue();
            return new CheckoutFixture(booking.getBookingId(), booking.getBookingCode(), trip.getScheduleId(), checkout.merchantReference(), user.getEmail());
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

    private record CheckoutFixture(Long bookingId, String bookingCode, Long tripId, String reference, String email) {}

}
