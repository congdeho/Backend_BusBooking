package com.example.busbookingmanagement.application.dto.admin;

import java.util.List;

public record AdminSessionResponse(
        Long userId,
        String fullName,
        String email,
        List<String> roles,
        List<String> permissions,
        List<Long> depotIds
) {
}
