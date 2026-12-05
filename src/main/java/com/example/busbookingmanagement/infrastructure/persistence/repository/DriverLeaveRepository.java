package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.DriverLeave;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;

public interface DriverLeaveRepository extends JpaRepository<DriverLeave, Long>, JpaSpecificationExecutor<DriverLeave> {
    @Query("select count(l) > 0 from DriverLeave l where l.driver.driverId = :driverId and l.status not in (com.example.busbookingmanagement.domain.model.DriverLeave.Status.REJECTED, com.example.busbookingmanagement.domain.model.DriverLeave.Status.CANCELLED) and l.fromDate <= :toDate and l.toDate >= :fromDate")
    boolean hasConflict(@Param("driverId") Long driverId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
