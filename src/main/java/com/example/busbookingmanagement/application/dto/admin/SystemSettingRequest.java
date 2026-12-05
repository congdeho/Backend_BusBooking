package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.*;

public record SystemSettingRequest(@NotBlank @Size(max=2000) String value, Long version) { }
