package com.example.busbookingmanagement.application.dto.admin;

import jakarta.validation.constraints.NotBlank;

public record SupportCommentRequest(@NotBlank String content, boolean internalNote) { }
