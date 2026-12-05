package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminRbacService;
import com.example.busbookingmanagement.domain.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/v1/rbac")
@RequiredArgsConstructor
public class AdminRbacController {
    private final AdminRbacService service;

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('rbac.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<PermissionResponse> permissions() { return service.permissions(); }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('rbac.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<AdminRoleResponse> roles() { return service.roles(); }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('rbac.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminRoleResponse createRole(@Valid @RequestBody RoleCreateRequest request) {
        return service.createRole(request);
    }

    @GetMapping("/staff")
    @PreAuthorize("hasAuthority('rbac.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<AdminStaffResponse> staff(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) User.Status status,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(defaultValue = "userId,desc") String sort) {
        String[] parts = sort.split(",", 2);
        boolean ascending = parts.length > 1 && "asc".equalsIgnoreCase(parts[1]);
        return PageResponse.from(service.staff(q, status, new PageQuery(page, size, parts[0], ascending)));
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('rbac.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminStaffResponse createStaff(@Valid @RequestBody StaffCreateRequest request) {
        return service.createStaff(request);
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('rbac.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminRoleResponse updatePermissions(@PathVariable Long roleId, @Valid @RequestBody RolePermissionUpdateRequest request) {
        return service.updateRolePermissions(roleId, request);
    }

    @PutMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('rbac.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> updateUserRoles(@PathVariable Long userId, @Valid @RequestBody UserRoleUpdateRequest request) {
        service.updateUserRoles(userId, request);
        return ResponseEntity.noContent().build();
    }
}
