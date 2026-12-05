package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name="stops")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Stop extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long stopId;
    @Column(nullable=false,unique=true,length=30) private String code;
    @Column(nullable=false,length=150) private String name;
    @Column(nullable=false,length=255) private String address;
    @Column(precision=10,scale=7) private BigDecimal latitude;
    @Column(precision=10,scale=7) private BigDecimal longitude;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Status status;
    public enum Status { ACTIVE, INACTIVE, ARCHIVED }
}
