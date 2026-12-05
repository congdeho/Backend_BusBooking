package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "support_cases")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SupportCase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long supportCaseId;
    @Column(nullable = false, unique = true, length = 40) private String caseCode;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false) private User customer;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "assigned_to_user_id") private User assignedTo;
    @Column(nullable = false, length = 200) private String subject;
    @Lob @Column(nullable = false, columnDefinition = "TEXT") private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) @Builder.Default private Priority priority = Priority.NORMAL;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) @Builder.Default private Status status = Status.OPEN;
    private Instant dueAt;
    private Instant resolvedAt;
    @Builder.Default private Instant createdAt = Instant.now();
    @Builder.Default private Instant updatedAt = Instant.now();
    @Version private Long version;
    public enum Priority { LOW, NORMAL, HIGH, URGENT }
    public enum Status { OPEN, IN_PROGRESS, WAITING_CUSTOMER, RESOLVED, CLOSED }
}
