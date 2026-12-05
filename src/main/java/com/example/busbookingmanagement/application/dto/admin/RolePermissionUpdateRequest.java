package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record RolePermissionUpdateRequest(@NotNull Set<String> permissionCodes) {
}
