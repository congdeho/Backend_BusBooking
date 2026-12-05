package com.example.busbookingmanagement.domain.model;
import jakarta.persistence.*;import lombok.*;import java.time.Instant;
@Entity @Table(name="ticket_events") @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class TicketEvent{ @Id@GeneratedValue(strategy=GenerationType.IDENTITY)private Long ticketEventId;@ManyToOne(fetch=FetchType.LAZY,optional=false)@JoinColumn(name="ticket_id")private Ticket ticket;@Column(nullable=false,length=40)private String eventType;@Column(length=40)private String fromStatus;@Column(length=40)private String toStatus;private Long actorUserId;@Column(length=100)private String deviceId;@Column(length=255)private String details;@Column(nullable=false)private Instant occurredAt;}
