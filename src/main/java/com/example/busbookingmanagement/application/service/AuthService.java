package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.request.AuthRequest;
import com.example.busbookingmanagement.application.dto.response.AuthResponse;
import com.example.busbookingmanagement.application.dto.request.RegisterRequest;
public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(AuthRequest request);
    AuthResponse authenticateGoogle(String idToken);
}
