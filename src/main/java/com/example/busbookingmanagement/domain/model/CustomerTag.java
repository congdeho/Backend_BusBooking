package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "customer_tags")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerTag {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customerTagId;
    @Column(nullable = false, unique = true, length = 50) private String code;
    @Column(nullable = false, length = 100) private String name;
    @Column(length = 20) private String color;
    @Column(nullable = false) @Builder.Default private boolean active = true;
}
