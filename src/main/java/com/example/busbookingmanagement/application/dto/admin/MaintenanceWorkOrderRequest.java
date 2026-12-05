package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.MaintenanceWorkOrder;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public record MaintenanceWorkOrderRequest(@NotNull Long busId, Long vendorId, @NotNull MaintenanceWorkOrder.Type type,
                                          @NotBlank @Size(max=255) String description, Instant scheduledAt,
                                          @Min(0) Long odometerKm, @DecimalMin("0.00") BigDecimal totalCost) { }
