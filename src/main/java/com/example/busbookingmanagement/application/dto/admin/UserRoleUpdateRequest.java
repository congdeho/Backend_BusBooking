package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record UserRoleUpdateRequest(@NotNull @NotEmpty Set<Long> roleIds) {
}
