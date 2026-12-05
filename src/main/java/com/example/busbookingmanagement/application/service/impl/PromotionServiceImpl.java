package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.request.PromotionRequestDTO;
import com.example.busbookingmanagement.application.dto.response.PromotionResponseDTO;
import com.example.busbookingmanagement.domain.model.Promotion;
import com.example.busbookingmanagement.infrastructure.persistence.repository.PromotionRepository;
import com.example.busbookingmanagement.application.service.PromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

    private final PromotionRepository promotionRepository;

    private PromotionResponseDTO mapToDTO(Promotion p) {
        return PromotionResponseDTO.builder()
                .promotionId(p.getPromotionId())
                .code(p.getCode())
                .description(p.getDescription())
                .discountType(p.getDiscountType())
                .discountValue(p.getDiscountValue())
                .minOrderAmount(p.getMinOrderAmount())
                .totalQuota(p.getTotalQuota())
                .perCustomerQuota(p.getPerCustomerQuota())
                .usedCount(p.getUsedCount())
                .startDate(p.getStartDate())
                .endDate(p.getEndDate())
                .status(p.getStatus())
                .archived(p.isArchived())
                .version(p.getVersion())
                .build();
    }

    @Override
    public List<PromotionResponseDTO> getAll() {
        return promotionRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<PromotionResponseDTO> getByCode(String code) {
        return promotionRepository.findByCode(code).map(this::mapToDTO);
    }

    @Override
    public PromotionResponseDTO create(PromotionRequestDTO dto) {
        Promotion promotion = Promotion.builder()
                .code(dto.getCode())
                .description(dto.getDescription())
                .discountType(dto.getDiscountType())
                .discountValue(dto.getDiscountValue())
                .minOrderAmount(dto.getMinOrderAmount() == null ? java.math.BigDecimal.ZERO : dto.getMinOrderAmount())
                .totalQuota(dto.getTotalQuota()).perCustomerQuota(dto.getPerCustomerQuota())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .status(dto.getStatus() == null ? Promotion.Status.DRAFT : dto.getStatus())
                .build();

        Promotion saved = promotionRepository.save(promotion);
        return mapToDTO(saved);
    }

    @Override
    public PromotionResponseDTO update(Long id, PromotionRequestDTO dto) {
        Promotion promotion = promotionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Promotion not found"));

        promotion.setCode(dto.getCode());
        promotion.setDescription(dto.getDescription());
        promotion.setDiscountType(dto.getDiscountType());
        promotion.setDiscountValue(dto.getDiscountValue());
        promotion.setMinOrderAmount(dto.getMinOrderAmount() == null ? java.math.BigDecimal.ZERO : dto.getMinOrderAmount());
        promotion.setTotalQuota(dto.getTotalQuota());
        promotion.setPerCustomerQuota(dto.getPerCustomerQuota());
        promotion.setStartDate(dto.getStartDate());
        promotion.setEndDate(dto.getEndDate());
        if (dto.getStatus() != null) promotion.setStatus(dto.getStatus());

        Promotion updated = promotionRepository.save(promotion);
        return mapToDTO(updated);
    }

    @Override
    public void delete(Long id) {
        Promotion promotion = promotionRepository.findById(id).orElseThrow(() -> new RuntimeException("Promotion not found"));
        promotion.setArchived(true);
        promotion.setStatus(Promotion.Status.ARCHIVED);
        promotionRepository.save(promotion);
    }
}
