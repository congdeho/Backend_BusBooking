package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.admin.AdminSessionResponse;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.domain.model.UserRole;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminSessionService {
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final StaffDepotScopeRepository staffDepotScopeRepository;

    @Transactional(readOnly = true)
    public AdminSessionResponse get(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        List<UserRole> assignments = userRoleRepository.findWithRoleByUserId(user.getUserId());
        List<String> roles = new ArrayList<>(assignments.stream().map(item -> item.getRole().getRoleName()).toList());
        List<Long> roleIds = new ArrayList<>(assignments.stream().map(item -> item.getRole().getRoleId()).toList());
        if (roles.isEmpty() && user.getRole() != null) {
            roles.add(user.getRole().getRoleName());
            roleIds.add(user.getRole().getRoleId());
        }
        List<String> permissions = roleIds.isEmpty() ? List.of() : rolePermissionRepository.findPermissionCodesByRoleIds(roleIds);
        return new AdminSessionResponse(user.getUserId(), user.getFullName(), user.getEmail(), roles, permissions,
                staffDepotScopeRepository.findDepotIdsByUserId(user.getUserId()));
    }
}
