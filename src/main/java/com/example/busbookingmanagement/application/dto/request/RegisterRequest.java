package com.example.busbookingmanagement.application.dto.request;


import lombok.Data;

@Data
public class RegisterRequest {
    private String fullName;
    private String email;
    private String password;
    private String phone;
}

