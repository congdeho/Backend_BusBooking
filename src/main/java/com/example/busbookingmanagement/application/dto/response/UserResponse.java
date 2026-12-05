package com.example.busbookingmanagement.application.dto.response;

import com.example.busbookingmanagement.domain.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private Long roleId;
    private String roleName;
    private User.Status status;
}
