package com.example.busbookingmanagement.domain.model;
import jakarta.persistence.*;import lombok.*;import java.time.Instant;
@Entity @Table(name="check_in_records") @Getter@Setter@Builder@NoArgsConstructor@AllArgsConstructor
public class CheckInRecord{ @Id@GeneratedValue(strategy=GenerationType.IDENTITY)private Long checkInRecordId;@ManyToOne(fetch=FetchType.LAZY,optional=false)@JoinColumn(name="ticket_id")private Ticket ticket;@Column(nullable=false,unique=true,length=100)private String idempotencyKey;@Column(nullable=false,length=30)private String action;@Column(nullable=false,length=30)private String resultStatus;@Column(length=100)private String deviceId;private Long actorUserId;@Column(nullable=false)private Instant scannedAt;}
