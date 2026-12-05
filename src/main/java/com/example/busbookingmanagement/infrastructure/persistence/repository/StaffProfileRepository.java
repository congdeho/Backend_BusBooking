package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.StaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {
    Optional<StaffProfile> findByUserUserId(Long userId);
    Optional<StaffProfile> findByEmployeeCode(String employeeCode);

    @Query("select p from StaffProfile p left join fetch p.primaryDepot where p.user.userId in :userIds")
    List<StaffProfile> findWithPrimaryDepotByUserIds(@Param("userIds") List<Long> userIds);
}
