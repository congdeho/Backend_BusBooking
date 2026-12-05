package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "customer_consents", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "consent_type"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerConsent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerConsentId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Enumerated(EnumType.STRING) @Column(name = "consent_type", nullable = false, length = 40) private Type type;
    @Column(nullable = false) private boolean granted;
    @Column(length = 50) private String source;
    @Column(length = 40) private String policyVersion;
    @Column(nullable = false) private Instant capturedAt;
    public enum Type { MARKETING_EMAIL, MARKETING_SMS, TERMS, PRIVACY }
}
