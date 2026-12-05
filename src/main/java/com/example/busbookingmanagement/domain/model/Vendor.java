package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vendors")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Vendor extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long vendorId;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(length = 30)
    private String phone;
    @Column(length = 190)
    private String email;
    private String address;
    @Column(nullable = false)
    private boolean active;
}
