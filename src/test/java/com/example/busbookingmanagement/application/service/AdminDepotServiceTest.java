package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.admin.DepotRequest;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.port.out.DepotStore;
import com.example.busbookingmanagement.domain.model.Depot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminDepotServiceTest {
    @Test
    void rejectsDuplicateDepotCode() {
        DepotStore depotStore = new DepotStore() {
            public PageResult<Depot> search(String q, Depot.Status status, Depot.Type type, PageQuery pageQuery) { return new PageResult<>(List.of(), 0, 20, 0, 0); }
            public Optional<Depot> findById(Long id) { return Optional.empty(); }
            public boolean existsByCode(String code) { return "SG01".equals(code); }
            public Depot save(Depot depot) { return depot; }
            public long occupiedSlotCount(Long depotId) { return 0; }
        };
        AdminDepotService service = new AdminDepotService(depotStore, null, null, null);
        DepotRequest request = new DepotRequest("sg01", "Bãi Sài Gòn", Depot.Type.PARKING_YARD,
                "Quận 1", null, null, null, 100, Depot.Status.ACTIVE);
        assertThrows(ConflictException.class, () -> service.create(request));
    }
}
