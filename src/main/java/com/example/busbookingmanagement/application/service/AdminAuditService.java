package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.dto.admin.AuditLogResponse;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminAuditService {
    private final AuditPort auditPort;

    @Transactional(readOnly = true)
    public PageResult<AuditLogResponse> search(String action, String resourceType, Long actorUserId,
                                               Instant from, Instant to, PageQuery query) {
        AdminDepotAccess.requireGlobal();
        var result = auditPort.search(action, resourceType, actorUserId, from, to, query);
        var content = result.content().stream().map(log -> new AuditLogResponse(log.getAuditLogId(), log.getActorUserId(),
                log.getAction(), log.getResourceType(), log.getResourceId(), log.getTraceId(), log.getDetails(), log.getOccurredAt())).toList();
        return new PageResult<>(content, result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
