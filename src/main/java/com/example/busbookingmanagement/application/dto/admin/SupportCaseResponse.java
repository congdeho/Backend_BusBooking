package com.example.busbookingmanagement.application.dto.admin;

import com.example.busbookingmanagement.domain.model.SupportCase;
import java.time.Instant;
import java.util.List;

public record SupportCaseResponse(Long id, String code, Long customerId, String customerName, Long assignedToUserId,
        String assignedToName, String subject, String description, SupportCase.Priority priority, SupportCase.Status status,
        Instant dueAt, Instant resolvedAt, Instant createdAt, Instant updatedAt, Long version, List<Comment> comments) {
    public record Comment(Long id, Long authorUserId, String authorName, String content, boolean internalNote, Instant createdAt) { }
}
