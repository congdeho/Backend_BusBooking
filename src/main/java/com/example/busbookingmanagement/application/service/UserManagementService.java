package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.request.UserRequest;
import com.example.busbookingmanagement.application.dto.response.UserResponse;

import java.util.List;
import java.util.Optional;

/**
 * HTTP-facing user use cases. This boundary keeps persistence entities out of
 * the user management controller while the legacy UserService is migrated.
 */
public interface UserManagementService {
    List<UserResponse> getAll();

    Optional<UserResponse> getById(Long id);

    UserResponse create(UserRequest request);

    UserResponse update(Long id, UserRequest request);

    void delete(Long id);
}
