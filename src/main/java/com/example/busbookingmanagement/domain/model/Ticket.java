package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ticketId;
    @Column(unique=true,length=50) private String ticketCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    private Double price;

    // Store QR code as a large object (can be PNG bytes encoded as Base64 string or long text)
    @Lob
    @Column(name = "qr_code", columnDefinition = "TEXT")
    private String qrCode;
    @Column(length=1000) private String qrPayload;
    @Column(length=80) private String qrNonce;
    private java.time.Instant issuedAt;
    @Version private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.BOOKED;

    public enum Status {
        ISSUED, CHECKED_IN, BOARDED, USED, CANCELLED, REFUNDED, NO_SHOW,
        BOOKED
    }
}
