package com.example.busbookingmanagement.application.dto.request;

import com.example.busbookingmanagement.domain.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRequest {
    private String fullName;
    private String email;
    private String password;
    private String phone;
    private User.Status status;
}
