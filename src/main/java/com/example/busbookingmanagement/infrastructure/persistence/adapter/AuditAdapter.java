package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.domain.model.AuditLog;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.infrastructure.persistence.repository.AuditLogRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AuditAdapter implements AuditPort {
    private final AuditLogRepository repository;
    private final UserRepository userRepository;

    @Override
    public void record(String action, String resourceType, String resourceId, String details) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long actorId = null;
        if (auth != null && auth.isAuthenticated()) {
            actorId = userRepository.findByEmail(auth.getName()).map(User::getUserId).orElse(null);
        }
        repository.save(AuditLog.builder()
                .actorUserId(actorId)
                .action(action)
                .resourceType(resourceType)
                .resourceId(resourceId)
                .traceId(MDC.get("traceId"))
                .details(details)
                .build());
    }

    @Override
    public PageResult<AuditLog> search(String action, String resourceType, Long actorUserId, PageQuery query) {
        return search(action, resourceType, actorUserId, null, null, query);
    }

    @Override
    public PageResult<AuditLog> search(String action, String resourceType, Long actorUserId,
                                       Instant from, Instant to, PageQuery query) {
        var page = repository.findAll((root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (action != null && !action.isBlank()) predicates.add(cb.equal(root.get("action"), action));
            if (resourceType != null && !resourceType.isBlank()) predicates.add(cb.equal(root.get("resourceType"), resourceType));
            if (actorUserId != null) predicates.add(cb.equal(root.get("actorUserId"), actorUserId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            return cb.and(predicates.toArray(Predicate[]::new));
        }, PageRequest.of(query.page(), query.size(), Sort.by(Sort.Direction.DESC, "occurredAt")));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
