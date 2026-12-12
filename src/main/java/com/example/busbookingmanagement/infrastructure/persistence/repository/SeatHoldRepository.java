package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.SeatHold;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SeatHoldRepository extends JpaRepository<SeatHold,Long>{List<SeatHold> findByHoldTokenAndReleasedFalse(String token);
 List<SeatHold> findByInventoryScheduleScheduleIdAndReleasedFalse(Long tripId);
 boolean existsByInventoryInventoryIdIn(Collection<Long> ids);
 List<SeatHold> findByInventoryScheduleScheduleIdAndHoldTokenStartingWithAndReleasedFalse(Long tripId,String token);
}
