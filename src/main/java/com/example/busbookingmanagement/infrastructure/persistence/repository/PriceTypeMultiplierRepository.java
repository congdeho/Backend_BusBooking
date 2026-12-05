package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.PriceTypeMultiplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceTypeMultiplierRepository extends JpaRepository<PriceTypeMultiplier, Long> {
    List<PriceTypeMultiplier> findByActiveTrueOrderByPriorityDesc();
}
