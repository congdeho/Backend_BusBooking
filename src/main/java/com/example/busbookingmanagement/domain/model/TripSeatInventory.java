package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="trip_seat_inventory",uniqueConstraints=@UniqueConstraint(name="uk_trip_seat",columnNames={"schedule_id","seat_id"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class TripSeatInventory extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long inventoryId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="schedule_id") private Schedule schedule;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seat_id") private Seat seat;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Status status;
    @Column(precision=19,scale=2) private BigDecimal priceSnapshot;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="booking_id") private Booking booking;
    @Column(length=80) private String holdToken;
    private Instant holdExpiresAt;
    public enum Status { AVAILABLE, HELD, BOOKED, BLOCKED }
}
