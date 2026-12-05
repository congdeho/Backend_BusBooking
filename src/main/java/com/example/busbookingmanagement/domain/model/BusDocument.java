package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "bus_documents")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class BusDocument extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long busDocumentId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;
    @Column(nullable = false, length = 100)
    private String documentNumber;
    private LocalDate issuedDate;
    private LocalDate expiryDate;
    @Column(length = 500)
    private String fileUrl;
    public enum Type { REGISTRATION, INSPECTION, INSURANCE, PERMIT, OTHER }
}
