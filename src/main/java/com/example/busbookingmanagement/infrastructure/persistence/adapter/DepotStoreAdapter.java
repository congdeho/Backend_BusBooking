package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.port.out.DepotStore;
import com.example.busbookingmanagement.domain.model.Depot;
import com.example.busbookingmanagement.domain.model.ParkingSlot;
import com.example.busbookingmanagement.infrastructure.persistence.repository.DepotRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.ParkingSlotRepository;
import jakarta.persistence.criteria.Predicate;
import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DepotStoreAdapter implements DepotStore {
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "updatedAt", "code", "name", "status", "capacity");
    private final DepotRepository depotRepository;
    private final ParkingSlotRepository parkingSlotRepository;

    @Override
    public PageResult<Depot> search(String query, Depot.Status status, Depot.Type type, PageQuery pageQuery) {
        String sortBy = SORT_FIELDS.contains(pageQuery.sortBy()) ? pageQuery.sortBy() : "createdAt";
        Sort sort = Sort.by(pageQuery.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC, sortBy);
        Set<Long> scoped=AdminDepotAccess.depotIds();
        Page<Depot> page = depotRepository.findAll((root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!scoped.isEmpty()) predicates.add(root.get("depotId").in(scoped));
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("code")), pattern), cb.like(cb.lower(root.get("name")), pattern), cb.like(cb.lower(root.get("address")), pattern)));
            }
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (type != null) predicates.add(cb.equal(root.get("type"), type));
            return cb.and(predicates.toArray(Predicate[]::new));
        }, PageRequest.of(pageQuery.page(), pageQuery.size(), sort));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public Optional<Depot> findById(Long id) { return depotRepository.findById(id); }
    public boolean existsByCode(String code) { return depotRepository.existsByCodeIgnoreCase(code); }
    public Depot save(Depot depot) { return depotRepository.save(depot); }
    public long occupiedSlotCount(Long depotId) { return parkingSlotRepository.countByDepotDepotIdAndStatus(depotId, ParkingSlot.Status.OCCUPIED); }
}
