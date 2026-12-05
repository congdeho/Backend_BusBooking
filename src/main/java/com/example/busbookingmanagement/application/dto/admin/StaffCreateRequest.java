package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record StaffCreateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(max = 30) String phone,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 30) String employeeCode,
        @Size(max = 100) String jobTitle,
        Long primaryDepotId,
        Set<Long> depotIds,
        @NotEmpty Set<Long> roleIds
) {
    public StaffCreateRequest {
        depotIds = depotIds == null ? Set.of() : Set.copyOf(depotIds);
        roleIds = roleIds == null ? Set.of() : Set.copyOf(roleIds);
    }
}
