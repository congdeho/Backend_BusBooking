package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.TripSeatInventory;import jakarta.persistence.LockModeType;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.time.Instant;import java.time.LocalDateTime;import java.util.*;
public interface TripSeatInventoryRepository extends JpaRepository<TripSeatInventory,Long>{
 @EntityGraph(attributePaths = "seat")
 List<TripSeatInventory> findByScheduleScheduleIdOrderBySeatSeatNumber(Long scheduleId);
 long countByScheduleScheduleId(Long scheduleId);
 long countByScheduleScheduleIdAndStatus(Long scheduleId,TripSeatInventory.Status status);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select i from TripSeatInventory i where i.schedule.scheduleId=:tripId and i.seat.seatId in :seatIds order by i.seat.seatId")
 List<TripSeatInventory> lockByTripAndSeatIds(@Param("tripId")Long tripId,@Param("seatIds")Collection<Long> seatIds);
 @Modifying(flushAutomatically=true) @Query("update TripSeatInventory i set i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.AVAILABLE,i.holdToken=null,i.holdExpiresAt=null where i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.HELD and i.schedule.scheduleId=:tripId and i.holdExpiresAt<:now")
 int releaseExpired(@Param("tripId") Long tripId, @Param("now")Instant now);
 @Query("select count(i), " +
        "coalesce(sum(case when i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.BOOKED then 1 else 0 end),0), " +
        "coalesce(sum(case when i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.HELD then 1 else 0 end),0), " +
        "coalesce(sum(case when i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.BLOCKED then 1 else 0 end),0) " +
        "from TripSeatInventory i join i.schedule s " +
        "where (:from is null or s.departureTime >= :from) and (:until is null or s.departureTime < :until)")
 List<Object[]> occupancyTotals(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);
 @Query("select s.route.routeId, concat(s.route.startPoint, ' → ', s.route.endPoint), count(distinct s.scheduleId), count(i), " +
        "coalesce(sum(case when i.status=com.example.busbookingmanagement.domain.model.TripSeatInventory.Status.BOOKED then 1 else 0 end),0) " +
        "from TripSeatInventory i join i.schedule s " +
        "where (:from is null or s.departureTime >= :from) and (:until is null or s.departureTime < :until) " +
        "group by s.route.routeId, s.route.startPoint, s.route.endPoint order by count(i) desc, s.route.routeId")
 List<Object[]> performanceByRoute(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);
}
