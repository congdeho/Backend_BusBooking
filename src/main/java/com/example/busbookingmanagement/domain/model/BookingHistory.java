package com.example.busbookingmanagement.domain.model;
import jakarta.persistence.*;import lombok.*;import java.time.Instant;
@Entity @Table(name="booking_history") @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class BookingHistory{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)private Long bookingHistoryId;
 @ManyToOne(fetch=FetchType.LAZY,optional=false)@JoinColumn(name="booking_id")private Booking booking;
 @Column(nullable=false,length=40)private String fromStatus;@Column(nullable=false,length=40)private String toStatus;
 @Column(length=255)private String reason;private Long actorUserId;@Column(nullable=false)private Instant occurredAt;
}
