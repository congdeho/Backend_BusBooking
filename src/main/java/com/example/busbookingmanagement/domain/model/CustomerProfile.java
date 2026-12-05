package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "customer_profiles")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerProfile extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerProfileId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private LocalDate dateOfBirth;
    @Column(length = 20) private String gender;
    @Column(length = 255) private String address;
    @Column(nullable = false) @Builder.Default private boolean blacklisted = false;
    @Column(length = 500) private String blacklistReason;
    private LocalDate blacklistedUntil;
}
