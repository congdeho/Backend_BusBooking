package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="route_stops",uniqueConstraints=@UniqueConstraint(name="uk_route_stop_sequence",columnNames={"route_id","sequence_number"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class RouteStop {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long routeStopId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="route_id") private Route route;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="stop_id") private Stop stop;
    @Column(nullable=false) private Integer sequenceNumber;
    private Integer dwellMinutes;
    private Integer minutesFromOrigin;
    private Boolean pickupAllowed;
    private Boolean dropoffAllowed;
}
