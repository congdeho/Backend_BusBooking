package com.example.busbookingmanagement.presentation.rest;

import com.example.busbookingmanagement.application.dto.response.AuthResponse;
import com.example.busbookingmanagement.application.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class GoogleAuthController {

    private final AuthService authService;

    @PostMapping("/google")
    public ResponseEntity<?> googleSignIn(@RequestBody Map<String, String> body) {
        try {
            AuthResponse authResponse = authService.authenticateGoogle(body.get("idToken"));
            return ResponseEntity.ok(Map.of("token", authResponse.getToken(), "user", authResponse));
        } catch (IllegalArgumentException ex) {
            int status = "Missing idToken".equals(ex.getMessage()) ? 400 : 401;
            return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
        }
    }
}
