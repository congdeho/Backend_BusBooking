package com.example.busbookingmanagement.application.service.impl;

import com.example.busbookingmanagement.application.dto.request.AuthRequest;
import com.example.busbookingmanagement.application.dto.request.RegisterRequest;
import com.example.busbookingmanagement.application.dto.response.AuthResponse;
import com.example.busbookingmanagement.infrastructure.security.JwtUtil;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.domain.model.Role;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.RoleRepository;
import com.example.busbookingmanagement.application.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.UUID;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RestTemplate restTemplate;

    @Value("${google.clientId:}")
    private String googleClientId;

    @Override
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered");
        }

        Role customerRole = roleRepository.findByRoleName("CUSTOMER")
                .orElseThrow(() -> new RuntimeException("Role CUSTOMER not found"));

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(customerRole)
                .build();
        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getUserId(), user.getFullName(), user.getEmail(), user.getRole().getRoleName());
        return new AuthResponse(token, user.getFullName(), user.getPhone(), user.getRole().getRoleName(), user.getUserId(), user.getEmail());
    }

    @Override
    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        if (user.getStatus() == User.Status.INACTIVE || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        String token = jwtUtil.generateToken(user.getUserId(), user.getFullName(), user.getEmail(), user.getRole().getRoleName());
        return new AuthResponse(token, user.getFullName(), user.getPhone(), user.getRole().getRoleName(), user.getUserId(), user.getEmail());
    }

    @Override
    public AuthResponse authenticateGoogle(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Missing idToken");
        }
        if (googleClientId == null || googleClientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình đăng nhập Google");
        }
        if (idToken.length() > 8192) throw new IllegalArgumentException("Invalid token");

        ResponseEntity<Map<String, Object>> response;
        try {
            response = restTemplate.exchange(
                    UriComponentsBuilder.fromUriString("https://oauth2.googleapis.com/tokeninfo")
                            .queryParam("id_token", "{token}").encode().buildAndExpand(idToken).toUri(),
                    HttpMethod.GET,
                    HttpEntity.EMPTY,
                    new ParameterizedTypeReference<>() {
                    });
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa thể kết nối Google");
        } catch (org.springframework.web.client.RestClientException ex) {
            throw new IllegalArgumentException("Invalid token", ex);
        }

        Map<String, Object> payload = response.getBody();
        if (payload == null) {
            throw new IllegalArgumentException("Invalid token payload");
        }

        Object audience = payload.get("aud");
        if (audience == null || !audience.toString().equals(googleClientId.trim())) {
            throw new IllegalArgumentException("Invalid audience");
        }
        Object issuer = payload.get("iss");
        if (!"accounts.google.com".equals(issuer) && !"https://accounts.google.com".equals(issuer)) {
            throw new IllegalArgumentException("Invalid issuer");
        }
        try {
            if (Long.parseLong(String.valueOf(payload.get("exp"))) <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("Google ID token expired");
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid token expiration");
        }

        String email = (String) payload.get("email");
        String name = (String) payload.get("name");
        boolean emailVerified = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("email_verified", false)));
        if (email == null || !emailVerified) {
            throw new IllegalArgumentException("Email not verified or missing");
        }

        User user = userRepository.findByEmail(email).orElseGet(() -> createGoogleUser(email, name));
        if (user.getStatus() == User.Status.INACTIVE) throw new IllegalArgumentException("Tài khoản đã ngừng hoạt động");
        // Accounts created by older Google-login code may have a null status
        // because Lombok's builder did not apply the field initializer.
        if (user.getStatus() == null) {
            user.setStatus(User.Status.ACTIVE);
            user = userRepository.save(user);
        }
        String roleName = user.getRole() != null ? user.getRole().getRoleName() : "CUSTOMER";
        String token = jwtUtil.generateToken(user.getUserId(), user.getFullName(), user.getEmail(), roleName);

        return new AuthResponse(token, user.getFullName(), user.getPhone(), roleName, user.getUserId(), user.getEmail());
    }

    private User createGoogleUser(String email, String name) {
        Role customerRole = roleRepository.findByRoleName("CUSTOMER")
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .roleName("CUSTOMER")
                        .description("Default customer role")
                        .build()));

        return userRepository.save(User.builder()
                .email(email)
                .fullName(name != null ? name : "")
                .phone("")
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .role(customerRole)
                .status(User.Status.ACTIVE)
                .build());
    }
}
