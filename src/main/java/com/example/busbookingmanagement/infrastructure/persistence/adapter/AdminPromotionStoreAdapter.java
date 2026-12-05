package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminPromotionStore;
import com.example.busbookingmanagement.domain.model.Promotion;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminPromotionStoreAdapter implements AdminPromotionStore {
    private final PromotionRepository promotions;
    private final BookingRepository bookings;
    public PageResult<Promotion> search(String q, Promotion.Status status, PageQuery pq) {
        var page = promotions.findAll((root,cq,cb)->{
            List<Predicate> x=new ArrayList<>();
            if(status!=null)x.add(cb.equal(root.get("status"),status)); else x.add(cb.isFalse(root.get("archived")));
            if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(cb.or(cb.like(cb.lower(root.get("code")),v),cb.like(cb.lower(root.get("description")),v)));}
            return cb.and(x.toArray(Predicate[]::new));
        },PageRequest.of(pq.page(),pq.size(),Sort.by(pq.ascending()?Sort.Direction.ASC:Sort.Direction.DESC,"promotionId")));
        return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());
    }
    public Optional<Promotion> find(Long id){return promotions.findById(id);}
    public Promotion save(Promotion promotion){return promotions.save(promotion);}
    public boolean codeExists(String code,Long excludingId){return excludingId==null?promotions.existsByCodeIgnoreCase(code):promotions.existsByCodeIgnoreCaseAndPromotionIdNot(code,excludingId);}
    public boolean hasBookings(Long id){return bookings.existsByPromotionPromotionId(id);}
}
