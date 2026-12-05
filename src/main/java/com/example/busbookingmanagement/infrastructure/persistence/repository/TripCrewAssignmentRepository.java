package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.TripCrewAssignment;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;
public interface TripCrewAssignmentRepository extends JpaRepository<TripCrewAssignment,Long>{
 List<TripCrewAssignment> findByScheduleScheduleId(Long scheduleId);
 @Query("select count(c)>0 from TripCrewAssignment c join c.schedule s where c.driver.driverId=:driverId and s.scheduleId<>:excludedId and s.status not in (com.example.busbookingmanagement.domain.model.Schedule.Status.CANCELLED,com.example.busbookingmanagement.domain.model.Schedule.Status.ARRIVED,com.example.busbookingmanagement.domain.model.Schedule.Status.COMPLETED) and s.departureTime<:arrival and s.arrivalTime>:departure")
 boolean hasDriverConflict(@Param("driverId")Long driverId,@Param("excludedId")Long excludedId,@Param("departure")LocalDateTime departure,@Param("arrival")LocalDateTime arrival);
}
