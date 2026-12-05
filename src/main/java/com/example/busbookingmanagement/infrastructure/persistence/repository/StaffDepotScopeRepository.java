package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.StaffDepotScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StaffDepotScopeRepository extends JpaRepository<StaffDepotScope, Long> {
    @Query("select s.depot.depotId from StaffDepotScope s where s.staffProfile.user.userId = :userId")
    List<Long> findDepotIdsByUserId(@Param("userId") Long userId);

    @Query("select s from StaffDepotScope s join fetch s.depot where s.staffProfile.staffProfileId in :profileIds")
    List<StaffDepotScope> findWithDepotByProfileIds(@Param("profileIds") List<Long> profileIds);
}
