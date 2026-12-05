package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.domain.model.Depot;

import java.util.Optional;

public interface DepotStore {
    PageResult<Depot> search(String query, Depot.Status status, Depot.Type type, PageQuery pageQuery);
    Optional<Depot> findById(Long id);
    boolean existsByCode(String code);
    Depot save(Depot depot);
    long occupiedSlotCount(Long depotId);
}
