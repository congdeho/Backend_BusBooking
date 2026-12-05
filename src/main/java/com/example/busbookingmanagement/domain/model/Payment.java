package com.example.busbookingmanagement.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Method method;

    @Column(length = 100)
    private String transactionId;

    @Column(name = "merchant_reference", unique = true, length = 100)
    private String merchantReference;

    @Column(name = "response_code", length = 10)
    private String responseCode;

    @Column(name = "transaction_status", length = 10)
    private String transactionStatus;

    @Column(name = "bank_code", length = 30)
    private String bankCode;

    @Column(name = "gateway_pay_date")
    private LocalDateTime gatewayPayDate;

    @Lob
    @Column(name = "gateway_metadata", columnDefinition = "TEXT")
    private String gatewayMetadata;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Builder.Default
    private LocalDateTime paymentTime = LocalDateTime.now();

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Version
    private Long version;

    public enum Method {
        VNPAY, CASH, CARD
    }
    public enum Status {
        PENDING, SUCCESS, FAILED
    }
}
