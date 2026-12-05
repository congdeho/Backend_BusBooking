package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.SupportCase;
import jakarta.validation.constraints.*;
import java.time.Instant;

public record SupportCaseRequest(@NotNull Long customerId, Long assignedToUserId,
        @NotBlank @Size(max=200) String subject, @NotBlank String description,
        @NotNull SupportCase.Priority priority, Instant dueAt) { }
