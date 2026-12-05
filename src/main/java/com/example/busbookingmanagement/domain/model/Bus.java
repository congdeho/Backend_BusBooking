package com.example.busbookingmanagement.domain.model;

import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "buses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bus_id")
    private Long busId;

    @Column(name = "license_plate", nullable = false, unique = true)
    private String licensePlate;

    @Column(name = "bus_type")
    private String busType;

    private String manufacturer;

    @Column(name = "model_name")
    private String modelName;

    @Column(name = "manufacture_year")
    private Integer manufactureYear;

    @Column(name = "total_seats", nullable = false)
    private Integer totalSeats;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_depot_id")
    private Depot currentDepot;

    @Column(name = "odometer_km")
    private Long odometerKm;

    private LocalDate registrationExpiry;
    private LocalDate inspectionExpiry;
    private LocalDate insuranceExpiry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusStatus status;

    @Version
    private Long version;
}
