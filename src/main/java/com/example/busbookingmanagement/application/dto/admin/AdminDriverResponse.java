package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.Driver;
import java.time.LocalDate;
import java.util.List;

public record AdminDriverResponse(Long driverId, String fullName, String phone, String email, String licenseNumber,
                                  String licenseClass, LocalDate licenseExpiry, Long primaryDepotId, String primaryDepotName,
                                  Driver.Status status, List<String> alerts, Long version) {}
