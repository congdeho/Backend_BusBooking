package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.Promotion;
import java.util.Optional;

public interface AdminPromotionStore {
    PageResult<Promotion> search(String query, Promotion.Status status, PageQuery pageQuery);
    Optional<Promotion> find(Long id);
    Promotion save(Promotion promotion);
    boolean codeExists(String code, Long excludingId);
    boolean hasBookings(Long promotionId);
}
