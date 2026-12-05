package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.Promotion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service @RequiredArgsConstructor
public class AdminPromotionService {
    private final AdminPromotionStore store; private final AuditPort audit;
    @Transactional(readOnly=true) public PageResult<AdminPromotionResponse> search(String q,Promotion.Status status,PageQuery pq){var p=store.search(q,status,pq);return new PageResult<>(p.content().stream().map(this::response).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional public AdminPromotionResponse create(AdminPromotionRequest r){validate(r,null);Promotion p=Promotion.builder().code(r.code().trim().toUpperCase()).description(r.description()).discountType(r.discountType()).discountValue(r.discountValue()).minOrderAmount(orZero(r.minOrderAmount())).totalQuota(r.totalQuota()).perCustomerQuota(r.perCustomerQuota()).startDate(r.startDate()).endDate(r.endDate()).status(r.status()).build();p=store.save(p);audit.record("promotion.create","Promotion",p.getPromotionId().toString(),"code="+p.getCode());return response(p);}
    @Transactional public AdminPromotionResponse update(Long id,AdminPromotionRequest r){Promotion p=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy khuyến mãi"));if(p.isArchived())throw new ConflictException("Khuyến mãi đã được lưu trữ");if(store.hasBookings(id)&&(p.getDiscountType()!=r.discountType()||p.getDiscountValue().compareTo(r.discountValue())!=0))throw new ConflictException("Khuyến mãi đã phát sinh booking; không thể đổi loại hoặc giá trị giảm");validate(r,id);p.setCode(r.code().trim().toUpperCase());p.setDescription(r.description());p.setDiscountType(r.discountType());p.setDiscountValue(r.discountValue());p.setMinOrderAmount(orZero(r.minOrderAmount()));p.setTotalQuota(r.totalQuota());p.setPerCustomerQuota(r.perCustomerQuota());p.setStartDate(r.startDate());p.setEndDate(r.endDate());p.setStatus(r.status());p=store.save(p);audit.record("promotion.update","Promotion",id.toString(),"code="+p.getCode());return response(p);}
    @Transactional public AdminPromotionResponse archive(Long id){Promotion p=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy khuyến mãi"));p.setArchived(true);p.setStatus(Promotion.Status.ARCHIVED);p=store.save(p);audit.record("promotion.archive","Promotion",id.toString(),"code="+p.getCode());return response(p);}
    private void validate(AdminPromotionRequest r,Long id){if(store.codeExists(r.code().trim(),id))throw new ConflictException("Mã khuyến mãi đã tồn tại");if(r.endDate()!=null&&r.startDate()!=null&&!r.endDate().isAfter(r.startDate()))throw new ConflictException("Thời gian kết thúc phải sau thời gian bắt đầu");if(r.discountType()==Promotion.DiscountType.PERCENT&&r.discountValue().compareTo(BigDecimal.valueOf(100))>0)throw new ConflictException("Mức giảm phần trăm không được vượt quá 100");if(r.totalQuota()!=null&&r.perCustomerQuota()!=null&&r.perCustomerQuota()>r.totalQuota())throw new ConflictException("Quota mỗi khách không được lớn hơn quota tổng");}
    private BigDecimal orZero(BigDecimal v){return v==null?BigDecimal.ZERO:v;}
    private AdminPromotionResponse response(Promotion p){return new AdminPromotionResponse(p.getPromotionId(),p.getCode(),p.getDescription(),p.getDiscountType(),p.getDiscountValue(),p.getMinOrderAmount(),p.getTotalQuota(),p.getPerCustomerQuota(),p.getUsedCount(),p.getStartDate(),p.getEndDate(),p.getStatus(),p.isArchived(),p.getVersion());}
}
