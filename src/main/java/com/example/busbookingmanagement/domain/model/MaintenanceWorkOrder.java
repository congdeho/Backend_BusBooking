package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "maintenance_work_orders")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class MaintenanceWorkOrder extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long workOrderId;
    @Column(nullable = false, unique = true, length = 40)
    private String code;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id")
    private Vendor vendor;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;
    @Column(nullable = false, length = 255)
    private String description;
    private Instant scheduledAt;
    private Instant startedAt;
    private Instant completedAt;
    private Long odometerKm;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCost;

    public enum Type { PERIODIC, REPAIR, INSPECTION, EMERGENCY }
    public enum Status { DRAFT, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED }
}
