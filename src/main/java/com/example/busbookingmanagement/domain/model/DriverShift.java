package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "driver_shifts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DriverShift extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long driverShiftId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "driver_id")
    private Driver driver;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "depot_id")
    private Depot depot;
    @Column(nullable = false) private Instant startsAt;
    @Column(nullable = false) private Instant endsAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Status status;
    @Column(length = 255) private String note;
    public enum Status { PLANNED, CONFIRMED, COMPLETED, CANCELLED }
}
