package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.AdminPromotionRequest;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminPromotionServiceTest {
    @Test
    void usedPromotionCannotChangeDiscountSemantics() {
        Promotion existing = Promotion.builder().promotionId(1L).code("SALE10")
                .discountType(Promotion.DiscountType.PERCENT).discountValue(new BigDecimal("10"))
                .status(Promotion.Status.ACTIVE).build();
        AdminPromotionService service = new AdminPromotionService(new FakePromotionStore(existing), new NoopAudit());
        AdminPromotionRequest request = new AdminPromotionRequest("SALE10", "Đổi mức giảm",
                Promotion.DiscountType.PERCENT, new BigDecimal("20"), BigDecimal.ZERO,
                100, 1, null, null, Promotion.Status.ACTIVE, 0L);

        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("đã phát sinh booking");
    }

    private record FakePromotionStore(Promotion promotion) implements AdminPromotionStore {
        public PageResult<Promotion> search(String q,Promotion.Status s,PageQuery p){return new PageResult<>(List.of(),0,p.size(),0,0);}
        public Optional<Promotion> find(Long id){return Optional.of(promotion);}
        public Promotion save(Promotion p){return p;}
        public boolean codeExists(String code,Long id){return false;}
        public boolean hasBookings(Long id){return true;}
    }
    private static class NoopAudit implements AuditPort {
        public void record(String a,String r,String id,String d){}
        public PageResult<AuditLog> search(String a,String r,Long u,PageQuery p){return new PageResult<>(List.of(),0,p.size(),0,0);}
    }
}
