package com.example.busbookingmanagement.application.port.out;
import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.time.LocalDateTime;
import java.util.*;
public interface AdminOperationsStore {
 PageResult<Stop> searchStops(String q,Stop.Status status,PageQuery pq); Optional<Stop> findStop(Long id); boolean stopCodeExists(String code,Long excludingId); Stop saveStop(Stop stop);
 PageResult<Route> searchRoutes(String q,Route.Status status,PageQuery pq); Optional<Route> findRoute(Long id); boolean routeCodeExists(String code,Long excludingId); Route saveRoute(Route route); List<RouteStop> routeStops(Long routeId); void replaceRouteStops(Long routeId,List<RouteStop> stops);
 PageResult<Schedule> searchTrips(String q,Schedule.Status status,Long depotId,LocalDateTime from,LocalDateTime to,PageQuery pq); Optional<Schedule> findTrip(Long id); Optional<Schedule> findTripForUpdate(Long id); Schedule saveTrip(Schedule trip); boolean busConflict(Long busId,Long excludedId,LocalDateTime departure,LocalDateTime arrival); long activeBookingCount(Long tripId); long unsettledClosedBookingPayments(Long tripId);
 boolean hasBoardedPassengers(Long tripId);
 List<TripCrewAssignment> crew(Long tripId); boolean driverConflict(Long driverId,Long excludedTripId,LocalDateTime departure,LocalDateTime arrival); TripCrewAssignment saveCrew(TripCrewAssignment assignment); void deleteCrew(Long assignmentId);
}
