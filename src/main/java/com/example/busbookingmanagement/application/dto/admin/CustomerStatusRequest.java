package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.User;
import jakarta.validation.constraints.*;
public record CustomerStatusRequest(@NotNull User.Status status, @NotBlank @Size(max=500) String reason) {}
