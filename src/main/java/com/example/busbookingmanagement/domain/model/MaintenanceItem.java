package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "maintenance_items")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class MaintenanceItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long maintenanceItemId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private MaintenanceWorkOrder workOrder;
    @Column(nullable = false, length = 200)
    private String description;
    private Integer quantity;
    @Column(precision = 19, scale = 2)
    private BigDecimal unitCost;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalCost;
}
