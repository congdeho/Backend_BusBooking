package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.MaintenanceWorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface MaintenanceWorkOrderRepository extends JpaRepository<MaintenanceWorkOrder, Long>, JpaSpecificationExecutor<MaintenanceWorkOrder> {
    Optional<MaintenanceWorkOrder> findByCode(String code);
    boolean existsByBusBusIdAndStatusAndWorkOrderIdNot(Long busId, MaintenanceWorkOrder.Status status, Long workOrderId);
}
