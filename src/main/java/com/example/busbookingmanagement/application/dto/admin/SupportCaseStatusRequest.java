package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.SupportCase;
import jakarta.validation.constraints.NotNull;

public record SupportCaseStatusRequest(@NotNull SupportCase.Status status, Long assignedToUserId, Long version) { }
