package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminFleetStore;
import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;
import com.example.busbookingmanagement.infrastructure.persistence.repository.BusRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component @RequiredArgsConstructor
public class AdminFleetStoreAdapter implements AdminFleetStore {
    private static final Set<String> SORTS = Set.of("busId", "licensePlate", "status", "manufactureYear", "odometerKm");
    private final BusRepository repository;
    public PageResult<Bus> search(String query, BusStatus status, Long depotId, PageQuery pageQuery) {
        String sort = SORTS.contains(pageQuery.sortBy()) ? pageQuery.sortBy() : "busId";
        Set<Long> allowedDepots = AdminDepotAccess.depotIds();
        Page<Bus> page = repository.findAll((root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("licensePlate")), pattern), cb.like(cb.lower(root.get("busType")), pattern), cb.like(cb.lower(root.get("modelName")), pattern)));
            }
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (!allowedDepots.isEmpty()) p.add(root.get("currentDepot").get("depotId").in(allowedDepots));
            if (depotId != null) p.add(cb.equal(root.get("currentDepot").get("depotId"), depotId));
            return cb.and(p.toArray(Predicate[]::new));
        }, PageRequest.of(pageQuery.page(), pageQuery.size(), Sort.by(pageQuery.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC, sort)));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
    public Optional<Bus> find(Long id) { return repository.findById(id); }
    public Optional<Bus> findForUpdate(Long id) { return repository.findByIdForUpdate(id); }
    public boolean licensePlateExists(String plate, Long excludingId) { return repository.findByLicensePlate(plate).filter(bus -> !bus.getBusId().equals(excludingId)).isPresent(); }
    public Bus save(Bus bus) { return repository.save(bus); }
}
