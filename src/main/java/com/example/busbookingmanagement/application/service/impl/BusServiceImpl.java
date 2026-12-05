package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.response.BusResponse;
import com.example.busbookingmanagement.application.dto.request.BusRequest;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.Driver;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.application.port.out.BusStore;
import com.example.busbookingmanagement.application.port.out.DriverStore;
import com.example.busbookingmanagement.application.service.BusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusServiceImpl implements BusService {

    private final BusStore busRepository;
    private final DriverStore driverRepository;

    private BusResponse mapToDTO(Bus bus) {
        return BusResponse.builder()
                .busId(bus.getBusId())
                .licensePlate(bus.getLicensePlate())
                .busType(bus.getBusType())
                .totalSeats(bus.getTotalSeats())
                .driverName(bus.getDriver() != null ? bus.getDriver().getFullName() : null)
                .driverPhone(bus.getDriver() != null ? bus.getDriver().getPhone() : null)
                .status(bus.getStatus().name())
                .build();
    }


    @Override
    public List<BusResponse> getAll() {
        return busRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<BusResponse> getById(Long id) {
        return busRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    public Optional<BusResponse> getByLicensePlate(String licensePlate) {
        return busRepository.findByLicensePlate(licensePlate).map(this::mapToDTO);
    }

    @Override
    public BusResponse create(BusRequest request) {
        return mapToDTO(busRepository.save(toEntity(request)));
    }

    @Override
    public BusResponse update(Long id, BusRequest request) {
        return busRepository.findById(id)
                .map(existingBus -> {
                    existingBus.setLicensePlate(request.getLicensePlate());
                    existingBus.setBusType(request.getBusType());
                    existingBus.setTotalSeats(request.getTotalSeats());
                    existingBus.setStatus(request.getStatus() != null ? request.getStatus() : existingBus.getStatus());

                    if (request.getDriverId() != null) {
                        existingBus.setDriver(findDriver(request.getDriverId()));
                    }

                    return mapToDTO(busRepository.save(existingBus));
                })
                .orElseThrow(() -> new RuntimeException("Bus not found"));
    }

    private Bus toEntity(BusRequest request) {
        return Bus.builder()
                .licensePlate(request.getLicensePlate())
                .busType(request.getBusType())
                .totalSeats(request.getTotalSeats())
                .driver(request.getDriverId() != null ? findDriver(request.getDriverId()) : null)
                .status(request.getStatus() != null ? request.getStatus() : BusStatus.ACTIVE)
                .build();
    }

    private Driver findDriver(Long driverId) {
        return driverRepository.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found"));
    }


    @Override
    public void delete(Long id) {
        busRepository.deleteById(id);
    }
}
