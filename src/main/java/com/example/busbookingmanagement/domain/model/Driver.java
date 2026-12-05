package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "drivers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Driver {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long driverId;

    @Column(nullable = false)
    private String fullName;

    private String phone;
    private String licenseNumber;
    private String licenseClass;
    private LocalDate licenseExpiry;
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_depot_id")
    private Depot primaryDepot;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (status == null) status = Status.ACTIVE;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public enum Status {
        ACTIVE, ON_LEAVE, SUSPENDED, INACTIVE
    }
}
