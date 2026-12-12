package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.dto.admin.DepotRequest;
import com.example.busbookingmanagement.application.dto.admin.DepotResponse;
import com.example.busbookingmanagement.application.dto.admin.ParkingSlotRequest;
import com.example.busbookingmanagement.application.dto.admin.ParkingSlotResponse;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.application.port.out.BusStore;
import com.example.busbookingmanagement.application.port.out.DepotStore;
import com.example.busbookingmanagement.application.port.out.ParkingSlotStore;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.Depot;
import com.example.busbookingmanagement.domain.model.ParkingSlot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AdminDepotService {
    private final DepotStore depotStore;
    private final ParkingSlotStore parkingSlotStore;
    private final BusStore busStore;
    private final AuditPort auditPort;

    @Transactional(readOnly = true)
    public PageResult<DepotResponse> search(String query, Depot.Status status, Depot.Type type, PageQuery pageQuery) {
        PageResult<Depot> result = depotStore.search(query, status, type, pageQuery);
        List<DepotResponse> content = result.content().stream().map(this::toResponse).toList();
        return new PageResult<>(content, result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    @Transactional(readOnly = true)
    public DepotResponse get(Long id) {
        return toResponse(findDepot(id));
    }

    @Transactional
    public DepotResponse create(DepotRequest request) {
        AdminDepotAccess.requireGlobal();
        String code = normalizeCode(request.code());
        if (depotStore.existsByCode(code)) throw new ConflictException("Mã bãi đã tồn tại");
        Depot saved = depotStore.save(Depot.builder()
                .code(code)
                .name(request.name().trim())
                .type(request.type())
                .address(request.address().trim())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .phone(request.phone())
                .capacity(request.capacity())
                .status(request.status() == null ? Depot.Status.ACTIVE : request.status())
                .build());
        auditPort.record("depot.create", "Depot", saved.getDepotId().toString(), "code=" + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public DepotResponse update(Long id, DepotRequest request) {
        Depot depot = findDepot(id);
        String code = normalizeCode(request.code());
        if (!depot.getCode().equalsIgnoreCase(code) && depotStore.existsByCode(code)) {
            throw new ConflictException("Mã bãi đã tồn tại");
        }
        depot.setCode(code);
        depot.setName(request.name().trim());
        depot.setType(request.type());
        depot.setAddress(request.address().trim());
        depot.setLatitude(request.latitude());
        depot.setLongitude(request.longitude());
        depot.setPhone(request.phone());
        depot.setCapacity(request.capacity());
        if (request.status() != null) depot.setStatus(request.status());
        Depot saved = depotStore.save(depot);
        auditPort.record("depot.update", "Depot", id.toString(), "version=" + saved.getVersion());
        return toResponse(saved);
    }

    @Transactional
    public DepotResponse archive(Long id, String reason) {
        Depot depot = findDepot(id);
        if (depotStore.occupiedSlotCount(id) > 0) throw new ConflictException("Không thể lưu trữ bãi còn xe đang đỗ");
        depot.setStatus(Depot.Status.ARCHIVED);
        depot.setArchivedAt(Instant.now());
        Depot saved = depotStore.save(depot);
        auditPort.record("depot.archive", "Depot", id.toString(), "reason=" + safe(reason));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ParkingSlotResponse> listSlots(Long depotId) {
        findDepot(depotId);
        return parkingSlotStore.findByDepotId(depotId).stream().map(this::toSlotResponse).toList();
    }

    @Transactional
    public ParkingSlotResponse createSlot(Long depotId, ParkingSlotRequest request) {
        Depot depot = findDepot(depotId);
        Bus bus = request.currentBusId() == null ? null : busStore.findById(request.currentBusId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy xe"));
        if (bus != null) AdminDepotAccess.require(bus.getCurrentDepot());
        ParkingSlot slot = parkingSlotStore.save(ParkingSlot.builder()
                .depot(depot)
                .slotCode(normalizeCode(request.slotCode()))
                .currentBus(bus)
                .status(request.status() != null ? request.status() : (bus == null ? ParkingSlot.Status.AVAILABLE : ParkingSlot.Status.OCCUPIED))
                .build());
        auditPort.record("parking-slot.create", "ParkingSlot", slot.getParkingSlotId().toString(), "depotId=" + depotId);
        return toSlotResponse(slot);
    }

    private Depot findDepot(Long id) {
        Depot depot = depotStore.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bãi xe"));
        AdminDepotAccess.require(depot);
        return depot;
    }

    private DepotResponse toResponse(Depot depot) {
        return new DepotResponse(depot.getDepotId(), depot.getCode(), depot.getName(), depot.getType(), depot.getAddress(),
                depot.getLatitude(), depot.getLongitude(), depot.getPhone(), depot.getCapacity(), depot.getStatus(),
                depotStore.occupiedSlotCount(depot.getDepotId()), depot.getCreatedAt(), depot.getUpdatedAt(), depot.getVersion());
    }

    private ParkingSlotResponse toSlotResponse(ParkingSlot slot) {
        return new ParkingSlotResponse(slot.getParkingSlotId(), slot.getDepot().getDepotId(), slot.getSlotCode(),
                slot.getCurrentBus() != null ? slot.getCurrentBus().getBusId() : null,
                slot.getCurrentBus() != null ? slot.getCurrentBus().getLicensePlate() : null,
                slot.getStatus(), slot.getVersion());
    }

    private String normalizeCode(String value) { return value.trim().toUpperCase(Locale.ROOT); }
    private String safe(String value) { return value == null ? "" : value.replaceAll("[\\r\\n]", " "); }
}
