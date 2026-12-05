package com.example.busbookingmanagement.presentation.rest.admin;

import com.example.busbookingmanagement.application.dto.admin.AdminSessionResponse;
import com.example.busbookingmanagement.application.service.AdminSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/session")
@RequiredArgsConstructor
public class AdminSessionController {
    private final AdminSessionService service;

    @GetMapping
    public AdminSessionResponse current(Authentication authentication) {
        return service.get(authentication.getName());
    }
}
