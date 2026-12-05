package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.VehicleExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface VehicleExpenseRepository extends JpaRepository<VehicleExpense, Long>, JpaSpecificationExecutor<VehicleExpense> { }
