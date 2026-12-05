package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record CustomerProfileUpdateRequest(@NotBlank @Size(max=150) String fullName,
        @Size(max=30) String phone, LocalDate dateOfBirth, @Size(max=20) String gender, @Size(max=255) String address) {}
