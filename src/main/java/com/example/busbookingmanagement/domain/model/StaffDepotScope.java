package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "staff_depot_scopes", uniqueConstraints = @UniqueConstraint(columnNames = {"staff_profile_id", "depot_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffDepotScope {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long staffDepotScopeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "staff_profile_id", nullable = false)
    private StaffProfile staffProfile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "depot_id", nullable = false)
    private Depot depot;
}
