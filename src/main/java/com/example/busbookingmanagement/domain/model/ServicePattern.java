package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity @Table(name="service_patterns")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ServicePattern extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long servicePatternId;
    @Column(nullable=false,unique=true,length=40) private String code;
    @Column(nullable=false,length=150) private String name;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="route_id") private Route route;
    @Column(nullable=false,length=30) private String operatingDays;
    @Column(nullable=false) private LocalTime departureTime;
    @Column(nullable=false) private LocalDate effectiveFrom;
    @Column(nullable=false) private LocalDate effectiveTo;
    @Column(nullable=false) private Boolean active;
}
