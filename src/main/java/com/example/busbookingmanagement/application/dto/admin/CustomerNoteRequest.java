package com.example.busbookingmanagement.application.dto.admin;
import jakarta.validation.constraints.*;
public record CustomerNoteRequest(@NotBlank @Size(max=2000) String content) {}
