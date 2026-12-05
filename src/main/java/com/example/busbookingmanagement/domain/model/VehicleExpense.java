package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "vehicle_expenses")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class VehicleExpense extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long vehicleExpenseId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "depot_id")
    private Depot depot;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    private Instant incurredAt;
    private Long odometerKm;
    @Column(length = 255)
    private String note;

    public enum Type { FUEL, TOLL, REPAIR, CLEANING, PARKING, OTHER }
}
