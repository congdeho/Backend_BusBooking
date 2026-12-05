package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.MaintenanceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MaintenanceItemRepository extends JpaRepository<MaintenanceItem, Long> { List<MaintenanceItem> findByWorkOrderWorkOrderId(Long workOrderId); }
