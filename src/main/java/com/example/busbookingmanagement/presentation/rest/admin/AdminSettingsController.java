package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/v1/settings") @RequiredArgsConstructor
public class AdminSettingsController {
    private final AdminSettingsService service;
    @GetMapping @PreAuthorize("hasAuthority('settings.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public PageResponse<SystemSettingResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)String category,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="100")int size){return PageResponse.from(service.search(q,category,new PageQuery(page,size,"key",true)));}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('settings.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')") public SystemSettingResponse update(@PathVariable Long id,@Valid @RequestBody SystemSettingRequest request){return service.update(id,request);}
}
