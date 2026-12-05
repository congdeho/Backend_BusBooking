package com.example.busbookingmanagement.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class AuthResponse {
    private String token;
    private String fullName;
    private String phone; // added phone field
    private String role;
    private Long userId; // new field: user id
    private String email; // new field: user email
}
