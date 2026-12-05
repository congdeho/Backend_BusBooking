package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "customer_notes")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerNote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerNoteId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Column(nullable = false, length = 2000) private String content;
    private Long createdByUserId;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }
}
