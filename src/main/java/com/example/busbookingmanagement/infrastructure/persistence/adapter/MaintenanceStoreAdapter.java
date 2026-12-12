package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.MaintenanceStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component @RequiredArgsConstructor
public class MaintenanceStoreAdapter implements MaintenanceStore {
    private final MaintenanceWorkOrderRepository repository;
    private final VendorRepository vendorRepository;
    public PageResult<MaintenanceWorkOrder> search(String query, MaintenanceWorkOrder.Status status, Long busId, PageQuery pq) {
        Set<Long> scoped=AdminDepotAccess.depotIds();
        Page<MaintenanceWorkOrder> page = repository.findAll((root,cq,cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (query != null && !query.isBlank()) { String pattern = "%"+query.trim().toLowerCase(Locale.ROOT)+"%"; p.add(cb.or(cb.like(cb.lower(root.get("code")),pattern),cb.like(cb.lower(root.get("description")),pattern))); }
            if (!scoped.isEmpty()) p.add(root.get("bus").get("currentDepot").get("depotId").in(scoped));
            if (status != null) p.add(cb.equal(root.get("status"),status));
            if (busId != null) p.add(cb.equal(root.get("bus").get("busId"),busId));
            return cb.and(p.toArray(Predicate[]::new));
        }, PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"createdAt")));
        return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());
    }
    public Optional<MaintenanceWorkOrder> find(Long id) { return repository.findById(id); }
    public Optional<Vendor> findVendor(Long id) { return vendorRepository.findById(id); }
    public boolean hasOtherInProgressWorkOrder(Long busId, Long excludingWorkOrderId) {
        return repository.existsByBusBusIdAndStatusAndWorkOrderIdNot(
                busId, MaintenanceWorkOrder.Status.IN_PROGRESS, excludingWorkOrderId);
    }
    public MaintenanceWorkOrder save(MaintenanceWorkOrder order) { return repository.save(order); }
}
