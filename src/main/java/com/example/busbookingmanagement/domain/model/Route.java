package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "routes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long routeId;

    @Column(length = 30, unique = true)
    private String code;

    @Column(nullable = false)
    private String startPoint;

    @Column(nullable = false)
    private String endPoint;

    private Double distanceKm;

    @Column(nullable = false)
    private Double basePrice;

    private Double originalPrice;

    private String estimatedTime;

    @Enumerated(EnumType.STRING)
    private Status status;
    private Integer versionNumber;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    @Version private Long rowVersion;

    public enum Status { DRAFT, ACTIVE, INACTIVE, ARCHIVED }
}
