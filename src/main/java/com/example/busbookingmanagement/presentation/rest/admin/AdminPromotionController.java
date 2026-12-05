package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminPromotionService;
import com.example.busbookingmanagement.domain.model.Promotion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/v1/promotions") @RequiredArgsConstructor
public class AdminPromotionController {
    private final AdminPromotionService service;
    @GetMapping @PreAuthorize("hasAuthority('promotion.read') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public PageResponse<AdminPromotionResponse> search(@RequestParam(required=false)String q,@RequestParam(required=false)Promotion.Status status,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return PageResponse.from(service.search(q,status,new PageQuery(page,size,"promotionId",false)));}
    @PostMapping @PreAuthorize("hasAuthority('promotion.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminPromotionResponse create(@Valid @RequestBody AdminPromotionRequest request){return service.create(request);}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('promotion.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminPromotionResponse update(@PathVariable Long id,@Valid @RequestBody AdminPromotionRequest request){return service.update(id,request);}
    @PostMapping("/{id}/archive") @PreAuthorize("hasAuthority('promotion.manage') or hasAnyRole('ADMIN','SUPER_ADMIN')")
    public AdminPromotionResponse archive(@PathVariable Long id){return service.archive(id);}
}
