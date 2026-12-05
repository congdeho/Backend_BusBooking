package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.dto.response.PageResponse;
import com.example.busbookingmanagement.application.service.AdminFinanceService;
import com.example.busbookingmanagement.domain.model.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/v1/finance") @RequiredArgsConstructor
public class AdminFinanceController {
    private final AdminFinanceService service;
    @GetMapping("/summary") @PreAuthorize("hasAuthority('finance.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public FinanceSummaryResponse summary(){return service.summary();}
    @GetMapping("/payments") @PreAuthorize("hasAuthority('finance.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public PageResponse<AdminPaymentResponse> payments(@RequestParam(required=false)String q,@RequestParam(required=false)Payment.Status status,@RequestParam(required=false)Payment.Method method,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return PageResponse.from(service.payments(q,status,method,new PageQuery(page,size,"paymentTime",false)));}
    @GetMapping("/refunds") @PreAuthorize("hasAuthority('finance.read') or hasAnyRole('ADMIN','SUPER_ADMIN')") public PageResponse<AdminRefundResponse> refunds(@RequestParam(required=false)Refund.Status status,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return PageResponse.from(service.refunds(status,new PageQuery(page,size,"requestedAt",false)));}
    @PostMapping("/refunds") @PreAuthorize("hasAuthority('finance.refund') or hasAuthority('ticket.refund') or hasAnyRole('ADMIN','SUPER_ADMIN')") public AdminRefundResponse request(@Valid @RequestBody RefundRequest request){return service.request(request);}
    @PostMapping("/refunds/{id}/status") @PreAuthorize("hasAuthority('finance.refund') or hasAuthority('ticket.refund') or hasAnyRole('ADMIN','SUPER_ADMIN')") public AdminRefundResponse decide(@PathVariable Long id,@Valid @RequestBody RefundDecisionRequest request){return service.decide(id,request);}
}
