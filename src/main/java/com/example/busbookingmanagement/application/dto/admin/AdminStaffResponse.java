package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.User;

import java.util.List;

public record AdminStaffResponse(Long userId, String employeeCode, String fullName, String email, String phone,
                                 User.Status status, String jobTitle, Long primaryDepotId, String primaryDepotName,
                                 List<Long> depotIds, List<Long> roleIds, List<String> roleNames) {
}
