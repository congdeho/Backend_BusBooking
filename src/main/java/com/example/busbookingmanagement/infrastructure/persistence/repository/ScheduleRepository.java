package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long>, JpaSpecificationExecutor<Schedule> {

    List<Schedule> findByRoute_RouteId(Long routeId);

    List<Schedule> findByDepartureTimeBetween(LocalDateTime start, LocalDateTime end);

    @Query("""
            select s from Schedule s join fetch s.route join fetch s.bus
            where s.status in :statuses
            order by s.departureTime desc, s.scheduleId desc
            """)
    List<Schedule> findTicketBoardingTrips(@Param("statuses") List<Schedule.Status> statuses);

    // Find schedules for a given route where departureTime falls within a day
    List<Schedule> findByRoute_RouteIdAndDepartureTimeBetween(Long routeId, LocalDateTime start, LocalDateTime end);
    long countByStatusIn(List<Schedule.Status> statuses);
    long countByStatusInAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
            List<Schedule.Status> statuses, LocalDateTime from, LocalDateTime until);
    @Query("select count(s) > 0 from Schedule s where s.bus.busId=:busId and s.scheduleId<>:excludedId and s.status not in (com.example.busbookingmanagement.domain.model.Schedule.Status.CANCELLED,com.example.busbookingmanagement.domain.model.Schedule.Status.ARRIVED,com.example.busbookingmanagement.domain.model.Schedule.Status.COMPLETED) and s.departureTime < :arrival and s.arrivalTime > :departure")
    boolean hasBusConflict(@Param("busId")Long busId,@Param("excludedId")Long excludedId,@Param("departure")LocalDateTime departure,@Param("arrival")LocalDateTime arrival);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from Schedule s where s.scheduleId=:id")
    Optional<Schedule> findByIdForUpdate(@Param("id")Long id);
    @Query("select s from Schedule s where s.departureTime between :from and :to and " +
            "s.status not in (com.example.busbookingmanagement.domain.model.Schedule.Status.CANCELLED, " +
            "com.example.busbookingmanagement.domain.model.Schedule.Status.ARRIVED, " +
            "com.example.busbookingmanagement.domain.model.Schedule.Status.COMPLETED) and (s.bus is null or s.route is null)")
    List<Schedule> findUpcomingWithoutBusOrRoute(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
