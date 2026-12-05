package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RoleCreateRequest(
        @NotBlank
        @Size(max = 80)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "Tên vai trò chỉ gồm chữ in hoa, số và dấu gạch dưới")
        String roleName,
        @NotBlank @Size(max = 255) String description,
        Set<String> permissionCodes
) {
    public RoleCreateRequest {
        permissionCodes = permissionCodes == null ? Set.of() : Set.copyOf(permissionCodes);
    }
}
