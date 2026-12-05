package com.example.busbookingmanagement.application.dto.admin;

import java.util.List;

public record AdminRoleResponse(Long roleId, String roleName, String description, List<String> permissions) {
}
