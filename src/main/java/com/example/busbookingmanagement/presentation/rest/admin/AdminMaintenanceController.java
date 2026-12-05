package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminMaintenanceService;
import com.example.busbookingmanagement.domain.model.MaintenanceWorkOrder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/admin/v1/maintenance/work-orders") @RequiredArgsConstructor
public class AdminMaintenanceController {
    private final AdminMaintenanceService service;
    @GetMapping @PreAuthorize("hasAuthority('maintenance.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<MaintenanceWorkOrderResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)MaintenanceWorkOrder.Status status,@RequestParam(required=false)Long busId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return PageResponse.from(service.search(q,status,busId,new PageQuery(page,size,"createdAt",false)));}
    @PostMapping @PreAuthorize("hasAuthority('maintenance.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public MaintenanceWorkOrderResponse create(@Valid @RequestBody MaintenanceWorkOrderRequest request){return service.create(request);}
    @PostMapping("/{id}/status") @PreAuthorize("hasAuthority('maintenance.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public MaintenanceWorkOrderResponse transition(@PathVariable Long id,@RequestBody Map<String,String> body){return service.transition(id,MaintenanceWorkOrder.Status.valueOf(body.get("status")),body.get("reason"));}
}
