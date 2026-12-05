package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.DepotRequest;
import com.example.busbookingmanagement.application.dto.admin.DepotResponse;
import com.example.busbookingmanagement.application.dto.admin.ParkingSlotRequest;
import com.example.busbookingmanagement.application.dto.admin.ParkingSlotResponse;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminDepotService;
import com.example.busbookingmanagement.domain.model.Depot;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/v1/depots")
@RequiredArgsConstructor
public class AdminDepotController {
    private final AdminDepotService service;

    @GetMapping
    @PreAuthorize("hasAuthority('depot.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<DepotResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Depot.Status status,
            @RequestParam(required = false) Depot.Type type,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        String[] parts = sort.split(",", 2);
        PageQuery query = new PageQuery(page, size, parts[0], parts.length < 2 || !"desc".equalsIgnoreCase(parts[1]));
        return PageResponse.from(service.search(q, status, type, query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('depot.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DepotResponse get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    @PreAuthorize("hasAuthority('depot.create') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DepotResponse create(@Valid @RequestBody DepotRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('depot.update') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DepotResponse update(@PathVariable Long id, @Valid @RequestBody DepotRequest request) { return service.update(id, request); }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('depot.archive') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public DepotResponse archive(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        return service.archive(id, body == null ? null : body.get("reason"));
    }

    @GetMapping("/{id}/parking-slots")
    @PreAuthorize("hasAuthority('depot.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<ParkingSlotResponse> slots(@PathVariable Long id) { return service.listSlots(id); }

    @PostMapping("/{id}/parking-slots")
    @PreAuthorize("hasAuthority('depot.update') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ParkingSlotResponse createSlot(@PathVariable Long id, @Valid @RequestBody ParkingSlotRequest request) {
        return service.createSlot(id, request);
    }
}
