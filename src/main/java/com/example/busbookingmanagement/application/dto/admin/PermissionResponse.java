package com.example.busbookingmanagement.application.dto.admin;

public record PermissionResponse(Long permissionId, String code, String module, String action, String description) {
}
