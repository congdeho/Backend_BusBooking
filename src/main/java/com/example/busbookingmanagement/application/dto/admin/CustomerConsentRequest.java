package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.CustomerConsent;
import jakarta.validation.constraints.*;
public record CustomerConsentRequest(@NotNull CustomerConsent.Type type, boolean granted,
        @NotBlank @Size(max=50) String source, @Size(max=40) String policyVersion) {}
