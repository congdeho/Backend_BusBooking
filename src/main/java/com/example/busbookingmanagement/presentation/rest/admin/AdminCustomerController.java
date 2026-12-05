package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminCustomerService;
import com.example.busbookingmanagement.domain.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Admin Customers", description = "Customer CRM, account state, notes, tags and consents")
public class AdminCustomerController {
    private final AdminCustomerService service;

    @GetMapping
    @PreAuthorize("hasAuthority('customer.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Search customers with server-side pagination and masked PII")
    public PageResponse<AdminCustomerSummaryResponse> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) User.Status status, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(defaultValue = "userId,desc") String sort) {
        String[] parts = sort.split(",", 2);
        boolean ascending = parts.length > 1 && "asc".equalsIgnoreCase(parts[1]);
        return PageResponse.from(service.search(q, status, new PageQuery(page, size, parts[0], ascending)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('customer.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Get customer profile and booking, ticket and payment history")
    public AdminCustomerDetailResponse get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Update customer profile")
    public AdminCustomerDetailResponse update(@PathVariable Long id, @Valid @RequestBody CustomerProfileUpdateRequest request) { return service.update(id, request); }

    @PostMapping("/{id}/blacklist")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Add or remove a customer blacklist rule")
    public AdminCustomerDetailResponse blacklist(@PathVariable Long id, @Valid @RequestBody CustomerBlacklistRequest request) { return service.blacklist(id, request); }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Lock or unlock a customer account")
    public AdminCustomerDetailResponse status(@PathVariable Long id, @Valid @RequestBody CustomerStatusRequest request) { return service.changeStatus(id, request); }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Add an immutable internal customer note")
    public AdminCustomerDetailResponse note(@PathVariable Long id, @Valid @RequestBody CustomerNoteRequest request) { return service.addNote(id, request); }

    @PostMapping("/{id}/tags")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Create if needed and assign a tag")
    public AdminCustomerDetailResponse tag(@PathVariable Long id, @Valid @RequestBody CustomerTagRequest request) { return service.addTag(id, request); }

    @PutMapping("/{id}/consents")
    @PreAuthorize("hasAuthority('customer.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Record the latest customer consent state")
    public AdminCustomerDetailResponse consent(@PathVariable Long id, @Valid @RequestBody CustomerConsentRequest request) { return service.updateConsent(id, request); }
}
