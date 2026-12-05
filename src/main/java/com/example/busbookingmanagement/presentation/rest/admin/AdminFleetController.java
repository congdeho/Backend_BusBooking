package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminFleetService;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController @RequestMapping("/api/admin/v1/fleet/buses") @RequiredArgsConstructor
public class AdminFleetController {
    private final AdminFleetService service;
    @GetMapping @PreAuthorize("hasAuthority('fleet.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<FleetBusResponse> search(@RequestParam(required=false) String q, @RequestParam(required=false) BusStatus status,
                                                 @RequestParam(required=false) Long depotId, @RequestParam(defaultValue="0") int page,
                                                 @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="busId,desc") String sort) {
        String[] parts = sort.split(",",2);
        return PageResponse.from(service.search(q,status,depotId,new PageQuery(page,size,parts[0],parts.length<2 || !"desc".equalsIgnoreCase(parts[1]))));
    }
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('fleet.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public FleetBusResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping @PreAuthorize("hasAuthority('fleet.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public FleetBusResponse create(@Valid @RequestBody FleetBusRequest request) { return service.create(request); }
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('fleet.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public FleetBusResponse update(@PathVariable Long id, @Valid @RequestBody FleetBusRequest request) { return service.update(id,request); }
    @PostMapping("/{id}/status") @PreAuthorize("hasAuthority('fleet.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public FleetBusResponse status(@PathVariable Long id, @RequestBody Map<String,String> body) {
        return service.changeStatus(id, BusStatus.valueOf(body.get("status")), body.get("reason"));
    }
}
