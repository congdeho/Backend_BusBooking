package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminSupportService;
import com.example.busbookingmanagement.domain.model.SupportCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/v1/support-cases") @RequiredArgsConstructor
public class AdminSupportController {
    private final AdminSupportService service;
    @GetMapping @PreAuthorize("hasAuthority('support.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public PageResponse<SupportCaseResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)SupportCase.Status status,@RequestParam(required=false)SupportCase.Priority priority,@RequestParam(required=false)Long assigneeId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return PageResponse.from(service.search(q,status,priority,assigneeId,new PageQuery(page,size,"updatedAt",false)));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('support.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public SupportCaseResponse get(@PathVariable Long id){return service.get(id);}
    @PostMapping @PreAuthorize("hasAuthority('support.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')") public SupportCaseResponse create(@Valid @RequestBody SupportCaseRequest request){return service.create(request);}
    @PostMapping("/{id}/status") @PreAuthorize("hasAuthority('support.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')") public SupportCaseResponse status(@PathVariable Long id,@Valid @RequestBody SupportCaseStatusRequest request){return service.status(id,request);}
    @PostMapping("/{id}/comments") @PreAuthorize("hasAuthority('support.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')") public SupportCaseResponse comment(@PathVariable Long id,@Valid @RequestBody SupportCommentRequest request){return service.comment(id,request);}
}
