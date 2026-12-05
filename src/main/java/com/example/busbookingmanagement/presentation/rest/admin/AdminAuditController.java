package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.AuditLogResponse;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/admin/v1/audit-logs")
@RequiredArgsConstructor
public class AdminAuditController {
    private final AdminAuditService service;

    @GetMapping
    @PreAuthorize("hasAuthority('audit.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<AuditLogResponse> search(@RequestParam(required = false) String action,
                                                 @RequestParam(required = false) String resourceType,
                                                 @RequestParam(required = false) Long actorUserId,
                                                 @RequestParam(required = false) Instant from,
                                                 @RequestParam(required = false) Instant to,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "50") int size) {
        return PageResponse.from(service.search(action, resourceType, actorUserId, from, to,
                new PageQuery(page, size, "occurredAt", false)));
    }
}
