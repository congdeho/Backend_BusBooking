package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="trip_crew_assignments",uniqueConstraints=@UniqueConstraint(name="uk_trip_crew_role",columnNames={"schedule_id","role"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class TripCrewAssignment extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long tripCrewAssignmentId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="schedule_id") private Schedule schedule;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="driver_id") private Driver driver;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
    public enum Role { PRIMARY_DRIVER, SECONDARY_DRIVER, ATTENDANT }
}
