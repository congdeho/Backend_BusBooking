package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service @RequiredArgsConstructor
public class AdminFleetService {
    private final AdminFleetStore store;
    private final DepotStore depotStore;
    private final DriverStore driverStore;
    private final AuditPort auditPort;

    @Transactional(readOnly = true)
    public PageResult<FleetBusResponse> search(String query, BusStatus status, Long depotId, PageQuery pageQuery) {
        var result = store.search(query, status, depotId, pageQuery);
        return new PageResult<>(result.content().stream().map(this::response).toList(), result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    @Transactional(readOnly = true)
    public FleetBusResponse get(Long id) { return response(find(id)); }

    @Transactional
    public FleetBusResponse create(FleetBusRequest request) {
        String plate = normalizePlate(request.licensePlate());
        if (store.licensePlateExists(plate, null)) throw new ConflictException("Biển số đã tồn tại");
        Bus bus = new Bus();
        apply(bus, request, plate);
        Bus saved = store.save(bus);
        auditPort.record("fleet.create", "Bus", saved.getBusId().toString(), "plate=" + plate);
        return response(saved);
    }

    @Transactional
    public FleetBusResponse update(Long id, FleetBusRequest request) {
        Bus bus = find(id);
        String plate = normalizePlate(request.licensePlate());
        if (store.licensePlateExists(plate, id)) throw new ConflictException("Biển số đã tồn tại");
        apply(bus, request, plate);
        Bus saved = store.save(bus);
        auditPort.record("fleet.update", "Bus", id.toString(), "version=" + saved.getVersion());
        return response(saved);
    }

    @Transactional
    public FleetBusResponse changeStatus(Long id, BusStatus status, String reason) {
        Bus bus = find(id);
        bus.setStatus(status);
        Bus saved = store.save(bus);
        auditPort.record("fleet.status.change", "Bus", id.toString(), "status=" + status + ";reason=" + (reason == null ? "" : reason.replaceAll("[\\r\\n]", " ")));
        return response(saved);
    }

    private void apply(Bus bus, FleetBusRequest r, String plate) {
        bus.setLicensePlate(plate); bus.setBusType(r.busType().trim()); bus.setManufacturer(r.manufacturer()); bus.setModelName(r.modelName());
        bus.setManufactureYear(r.manufactureYear()); bus.setTotalSeats(r.totalSeats()); bus.setOdometerKm(r.odometerKm() == null ? 0 : r.odometerKm());
        bus.setRegistrationExpiry(r.registrationExpiry()); bus.setInspectionExpiry(r.inspectionExpiry()); bus.setInsuranceExpiry(r.insuranceExpiry()); bus.setStatus(r.status());
        bus.setDriver(r.driverId() == null ? null : driverStore.findById(r.driverId()).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài xế")));
        bus.setCurrentDepot(r.depotId() == null ? null : depotStore.findById(r.depotId()).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bãi")));
    }

    private Bus find(Long id) { return store.find(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy xe")); }
    private String normalizePlate(String value) { return value.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", ""); }
    private FleetBusResponse response(Bus b) {
        List<String> alerts = new ArrayList<>();
        LocalDate threshold = LocalDate.now().plusDays(30);
        if (b.getInspectionExpiry() != null && !b.getInspectionExpiry().isAfter(threshold)) alerts.add("Đăng kiểm sắp/hết hạn");
        if (b.getInsuranceExpiry() != null && !b.getInsuranceExpiry().isAfter(threshold)) alerts.add("Bảo hiểm sắp/hết hạn");
        if (b.getRegistrationExpiry() != null && !b.getRegistrationExpiry().isAfter(threshold)) alerts.add("Đăng ký sắp/hết hạn");
        return new FleetBusResponse(b.getBusId(), b.getLicensePlate(), b.getBusType(), b.getManufacturer(), b.getModelName(), b.getManufactureYear(), b.getTotalSeats(),
                b.getDriver() == null ? null : b.getDriver().getDriverId(), b.getDriver() == null ? null : b.getDriver().getFullName(),
                b.getCurrentDepot() == null ? null : b.getCurrentDepot().getDepotId(), b.getCurrentDepot() == null ? null : b.getCurrentDepot().getName(),
                b.getOdometerKm(), b.getRegistrationExpiry(), b.getInspectionExpiry(), b.getInsuranceExpiry(), b.getStatus(), alerts, b.getVersion());
    }
}
