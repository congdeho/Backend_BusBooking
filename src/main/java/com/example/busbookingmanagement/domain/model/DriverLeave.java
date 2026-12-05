package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity @Table(name = "driver_leaves")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DriverLeave extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long driverLeaveId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "driver_id")
    private Driver driver;
    @Column(nullable = false) private LocalDate fromDate;
    @Column(nullable = false) private LocalDate toDate;
    @Column(nullable = false, length = 255) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Status status;
    public enum Status { PENDING, APPROVED, REJECTED, CANCELLED }
}
