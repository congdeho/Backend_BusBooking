package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "system_settings")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SystemSetting {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long settingId;
    @Column(name = "setting_key", nullable = false, unique = true, length = 120) private String key;
    @Column(name = "setting_value", nullable = false, length = 2000) private String value;
    @Column(nullable = false, length = 60) private String category;
    @Column(length = 500) private String description;
    @Column(name = "is_sensitive", nullable = false)
    @Builder.Default private boolean sensitive = false;
    @Builder.Default private Instant updatedAt = Instant.now();
    private Long updatedByUserId;
    @Version private Long version;
}
