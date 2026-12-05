package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.request.UserRequest;
import com.example.busbookingmanagement.application.dto.response.UserResponse;
import com.example.busbookingmanagement.application.service.UserManagementService;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.application.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserManagementServiceImpl implements UserManagementService {
    private final UserService userService;

    @Override
    public List<UserResponse> getAll() {
        return userService.getAll().stream().map(this::toResponse).toList();
    }

    @Override
    public Optional<UserResponse> getById(Long id) {
        return userService.getById(id).map(this::toResponse);
    }

    @Override
    public UserResponse create(UserRequest request) {
        return toResponse(userService.create(toEntity(request)));
    }

    @Override
    public UserResponse update(Long id, UserRequest request) {
        return toResponse(userService.update(id, toEntity(request)));
    }

    @Override
    public void delete(Long id) {
        userService.delete(id);
    }

    private User toEntity(UserRequest request) {
        return User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(request.getPassword())
                .phone(request.getPhone())
                .status(request.getStatus() != null ? request.getStatus() : User.Status.ACTIVE)
                .build();
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .roleId(user.getRole() != null ? user.getRole().getRoleId() : null)
                .roleName(user.getRole() != null ? user.getRole().getRoleName() : null)
                .status(user.getStatus())
                .build();
    }
}
