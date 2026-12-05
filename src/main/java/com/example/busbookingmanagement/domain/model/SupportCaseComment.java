package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "support_case_comments")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SupportCaseComment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long supportCaseCommentId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "support_case_id", nullable = false) private SupportCase supportCase;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_user_id") private User author;
    @Lob @Column(nullable = false, columnDefinition = "TEXT") private String content;
    @Builder.Default private boolean internalNote = true;
    @Builder.Default private Instant createdAt = Instant.now();
}
