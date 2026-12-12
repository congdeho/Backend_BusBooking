package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refunds")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long refundId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 500)
    private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    @Builder.Default private Status status = Status.REQUESTED;
    private Long requestedByUserId;
    @Column(nullable = false)
    private boolean bookingCancellation;
    private Long decidedByUserId;
    @Column(length = 500) private String decisionNote;
    @Builder.Default private Instant requestedAt = Instant.now();
    private Instant decidedAt;
    private Instant completedAt;
    @Version private Long version;
    public enum Status { REQUESTED, APPROVED, REJECTED, COMPLETED }
}
