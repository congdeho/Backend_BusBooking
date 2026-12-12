package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.util.List;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface BusRepository extends JpaRepository<Bus, Long>, JpaSpecificationExecutor<Bus> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bus b where b.busId = :id")
    Optional<Bus> findByIdForUpdate(@Param("id") Long id);

    Optional<Bus> findByLicensePlate(String licensePlate);
    long countByStatus(BusStatus status);
    @Query("select b from Bus b where b.status <> com.example.busbookingmanagement.domain.model.enums.BusStatus.RETIRED and " +
            "((b.registrationExpiry is not null and b.registrationExpiry <= :threshold) or " +
            "(b.inspectionExpiry is not null and b.inspectionExpiry <= :threshold) or " +
            "(b.insuranceExpiry is not null and b.insuranceExpiry <= :threshold)) order by b.inspectionExpiry")
    List<Bus> findDocumentExpiryAlerts(@Param("threshold") LocalDate threshold);
}
