package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.dto.admin.AdminTripRequest;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.port.out.AdminOperationsStore;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.domain.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminOperationsServiceTest {
    @Test
    void rejectsTripWhoseArrivalIsNotAfterDeparture() {
        AdminOperationsService service = new AdminOperationsService(null, null, null, null, null, null);
        LocalDateTime departure = LocalDateTime.of(2026, 10, 1, 8, 0);
        AdminTripRequest request = new AdminTripRequest(1L, 1L, null, "A1", departure, departure.minusMinutes(1));
        assertThrows(ConflictException.class, () -> service.createTrip(request));
    }

    @Test
    void allowsUndoBoardingWithReasonWhenNobodyHasBoarded() {
        FakeOperationsStore store = new FakeOperationsStore(boardingTrip(), false);
        FakeAuditPort audit = new FakeAuditPort();
        AdminOperationsService service = new AdminOperationsService(store, null, null, null, audit, null);

        var response = service.transition(12L, Schedule.Status.OPEN_FOR_SALE, "Bấm nhầm");

        assertEquals(Schedule.Status.OPEN_FOR_SALE, response.status());
        assertEquals("from=BOARDING;status=OPEN_FOR_SALE;reason=Bấm nhầm", audit.details);
    }

    @Test
    void rejectsUndoBoardingWithoutReason() {
        FakeOperationsStore store = new FakeOperationsStore(boardingTrip(), false);
        AdminOperationsService service = new AdminOperationsService(store, null, null, null, new FakeAuditPort(), null);

        assertThrows(ConflictException.class,
                () -> service.transition(12L, Schedule.Status.OPEN_FOR_SALE, "  "));
        assertFalse(store.saved);
    }

    @Test
    void rejectsUndoBoardingAfterPassengerHasBoarded() {
        FakeOperationsStore store = new FakeOperationsStore(boardingTrip(), true);
        AdminOperationsService service = new AdminOperationsService(store, null, null, null, new FakeAuditPort(), null);

        ConflictException error = assertThrows(ConflictException.class,
                () -> service.transition(12L, Schedule.Status.OPEN_FOR_SALE, "Điều chỉnh vận hành"));

        assertEquals("Không thể hoàn tác vì đã có hành khách lên xe", error.getMessage());
        assertFalse(store.saved);
    }

    private Schedule boardingTrip() {
        Route route = new Route();
        route.setRouteId(3L);
        route.setCode("SG-DL");
        route.setStartPoint("TP.HCM");
        route.setEndPoint("Đà Lạt");
        Bus bus = new Bus();
        bus.setBusId(5L);
        bus.setLicensePlate("51B-123.45");
        return Schedule.builder()
                .scheduleId(12L)
                .route(route)
                .bus(bus)
                .status(Schedule.Status.BOARDING)
                .availableSeats(20)
                .departureTime(LocalDateTime.of(2026, 10, 1, 8, 0))
                .arrivalTime(LocalDateTime.of(2026, 10, 1, 14, 0))
                .build();
    }

    private static final class FakeOperationsStore implements AdminOperationsStore {
        private final Schedule trip;
        private final boolean boardedPassengers;
        private boolean saved;

        private FakeOperationsStore(Schedule trip, boolean boardedPassengers) {
            this.trip = trip;
            this.boardedPassengers = boardedPassengers;
        }

        @Override public Optional<Schedule> findTrip(Long id) { return Optional.of(trip); }
        @Override public Optional<Schedule> findTripForUpdate(Long id) { return Optional.of(trip); }
        @Override public Schedule saveTrip(Schedule value) { saved = true; return value; }
        @Override public long unsettledClosedBookingPayments(Long tripId) { return 0; }
        @Override public long activeBookingCount(Long tripId) { return 0; }
        @Override public boolean hasBoardedPassengers(Long tripId) { return boardedPassengers; }
        @Override public List<TripCrewAssignment> crew(Long tripId) { return List.of(); }
        @Override public PageResult<Stop> searchStops(String q, Stop.Status status, PageQuery pq) { throw new UnsupportedOperationException(); }
        @Override public Optional<Stop> findStop(Long id) { throw new UnsupportedOperationException(); }
        @Override public boolean stopCodeExists(String code, Long excludingId) { throw new UnsupportedOperationException(); }
        @Override public Stop saveStop(Stop stop) { throw new UnsupportedOperationException(); }
        @Override public PageResult<Route> searchRoutes(String q, Route.Status status, PageQuery pq) { throw new UnsupportedOperationException(); }
        @Override public Optional<Route> findRoute(Long id) { throw new UnsupportedOperationException(); }
        @Override public boolean routeCodeExists(String code, Long excludingId) { throw new UnsupportedOperationException(); }
        @Override public Route saveRoute(Route route) { throw new UnsupportedOperationException(); }
        @Override public List<RouteStop> routeStops(Long routeId) { throw new UnsupportedOperationException(); }
        @Override public void replaceRouteStops(Long routeId, List<RouteStop> stops) { throw new UnsupportedOperationException(); }
        @Override public PageResult<Schedule> searchTrips(String q, Schedule.Status status, Long depotId, LocalDateTime from, LocalDateTime to, PageQuery pq) { throw new UnsupportedOperationException(); }
        @Override public boolean busConflict(Long busId, Long excludedId, LocalDateTime departure, LocalDateTime arrival) { throw new UnsupportedOperationException(); }
        @Override public boolean driverConflict(Long driverId, Long excludedTripId, LocalDateTime departure, LocalDateTime arrival) { throw new UnsupportedOperationException(); }
        @Override public TripCrewAssignment saveCrew(TripCrewAssignment assignment) { throw new UnsupportedOperationException(); }
        @Override public void deleteCrew(Long assignmentId) { throw new UnsupportedOperationException(); }
    }

    private static final class FakeAuditPort implements AuditPort {
        private String details;
        @Override public void record(String action, String resourceType, String resourceId, String details) { this.details = details; }
        @Override public PageResult<AuditLog> search(String action, String resourceType, Long actorUserId, PageQuery pageQuery) { throw new UnsupportedOperationException(); }
    }
}
