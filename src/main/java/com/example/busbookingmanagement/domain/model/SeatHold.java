package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="seat_holds")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SeatHold extends BaseAuditableEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long seatHoldId;
    @Column(nullable=false,unique=true,length=80) private String holdToken;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="inventory_id") private TripSeatInventory inventory;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="booking_id") private Booking booking;
    @Column(nullable=false) private Instant expiresAt;
    @Column(nullable=false) private Boolean released;
}
