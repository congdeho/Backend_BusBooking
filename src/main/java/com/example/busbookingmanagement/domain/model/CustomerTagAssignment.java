package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "customer_tag_assignments", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "customer_tag_id"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerTagAssignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerTagAssignmentId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_tag_id") private CustomerTag tag;
    @Column(nullable = false, updatable = false) private Instant assignedAt;
    @PrePersist void onCreate() { if (assignedAt == null) assignedAt = Instant.now(); }
}
