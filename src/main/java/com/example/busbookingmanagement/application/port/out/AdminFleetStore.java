package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.domain.model.Bus;
import com.example.busbookingmanagement.domain.model.enums.BusStatus;

import java.util.Optional;

public interface AdminFleetStore {
    PageResult<Bus> search(String query, BusStatus status, Long depotId, PageQuery pageQuery);
    Optional<Bus> find(Long id);
    Optional<Bus> findForUpdate(Long id);
    boolean licensePlateExists(String licensePlate, Long excludingId);
    Bus save(Bus bus);
}
