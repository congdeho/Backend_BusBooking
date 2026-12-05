package com.example.busbookingmanagement.application.dto.admin;

import java.time.Instant;

public record AuditLogResponse(Long auditLogId, Long actorUserId, String action, String resourceType,
                               String resourceId, String traceId, String details, Instant occurredAt) {
}
