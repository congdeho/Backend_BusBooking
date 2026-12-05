package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.response.BusResponse;
import com.example.busbookingmanagement.application.dto.request.BusRequest;

import java.util.List;
import java.util.Optional;

public interface BusService {
    List<BusResponse> getAll();
    Optional<BusResponse> getById(Long id);
    Optional<BusResponse> getByLicensePlate(String licensePlate);
    BusResponse create(BusRequest request);
    BusResponse update(Long id, BusRequest request);
    void delete(Long id);
}
