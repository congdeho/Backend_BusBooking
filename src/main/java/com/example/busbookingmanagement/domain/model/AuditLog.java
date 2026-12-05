package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long auditLogId;
    private Long actorUserId;
    @Column(nullable = false, length = 100)
    private String action;
    @Column(nullable = false, length = 80)
    private String resourceType;
    @Column(length = 80)
    private String resourceId;
    @Column(length = 45)
    private String ipAddress;
    @Column(length = 120)
    private String traceId;
    @Lob
    @Column(columnDefinition = "TEXT")
    private String details;
    @Column(nullable = false, updatable = false)
    private Instant occurredAt;

    @PrePersist
    void onCreate() {
        if (occurredAt == null) occurredAt = Instant.now();
    }
}
