package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;
public record CustomerTagRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{2,50}") String code,
        @NotBlank @Size(max=100) String name, @Pattern(regexp="^#[0-9A-Fa-f]{6}$") String color) {}
