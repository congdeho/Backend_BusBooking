package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.DriverShift;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

public interface DriverShiftRepository extends JpaRepository<DriverShift, Long>, JpaSpecificationExecutor<DriverShift> {
    @Query("select count(s) > 0 from DriverShift s where s.driver.driverId = :driverId and s.status <> com.example.busbookingmanagement.domain.model.DriverShift.Status.CANCELLED and s.startsAt < :endsAt and s.endsAt > :startsAt")
    boolean hasConflict(@Param("driverId") Long driverId, @Param("startsAt") Instant startsAt, @Param("endsAt") Instant endsAt);
}
