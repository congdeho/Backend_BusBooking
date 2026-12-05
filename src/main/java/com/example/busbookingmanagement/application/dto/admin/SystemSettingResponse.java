package com.example.busbookingmanagement.application.dto.admin;

import java.time.Instant;

public record SystemSettingResponse(Long id, String key, String value, String category, String description,
                                    boolean sensitive, Instant updatedAt, Long updatedByUserId, Long version) { }
