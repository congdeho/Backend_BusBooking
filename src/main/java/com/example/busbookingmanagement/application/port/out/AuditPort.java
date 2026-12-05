package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.domain.model.AuditLog;

import java.time.Instant;

public interface AuditPort {
    void record(String action, String resourceType, String resourceId, String details);
    PageResult<AuditLog> search(String action, String resourceType, Long actorUserId, PageQuery pageQuery);

    default PageResult<AuditLog> search(String action, String resourceType, Long actorUserId,
                                        Instant from, Instant to, PageQuery pageQuery) {
        return search(action, resourceType, actorUserId, pageQuery);
    }
}
