package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.MaintenanceWorkOrder;
import java.math.BigDecimal;
import java.time.Instant;

public record MaintenanceWorkOrderResponse(Long workOrderId, String code, Long busId, String licensePlate, Long vendorId,
                                           String vendorName, MaintenanceWorkOrder.Type type, MaintenanceWorkOrder.Status status,
                                           String description, Instant scheduledAt, Instant startedAt, Instant completedAt,
                                           Long odometerKm, BigDecimal totalCost, Long version) { }
