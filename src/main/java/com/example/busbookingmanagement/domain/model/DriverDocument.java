package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity @Table(name = "driver_documents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DriverDocument extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long driverDocumentId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "driver_id")
    private Driver driver;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Type type;
    @Column(nullable = false, length = 100)
    private String documentNumber;
    private LocalDate issuedDate;
    private LocalDate expiryDate;
    @Column(length = 500)
    private String fileUrl;
    public enum Type { DRIVER_LICENSE, HEALTH_CERTIFICATE, IDENTITY, CONTRACT, OTHER }
}
