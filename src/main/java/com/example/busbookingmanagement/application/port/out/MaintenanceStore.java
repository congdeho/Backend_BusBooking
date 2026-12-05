package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.util.Optional;

public interface MaintenanceStore {
    PageResult<MaintenanceWorkOrder> search(String query, MaintenanceWorkOrder.Status status, Long busId, PageQuery pageQuery);
    Optional<MaintenanceWorkOrder> find(Long id);
    Optional<Vendor> findVendor(Long id);
    boolean hasOtherInProgressWorkOrder(Long busId, Long excludingWorkOrderId);
    MaintenanceWorkOrder save(MaintenanceWorkOrder order);
}
