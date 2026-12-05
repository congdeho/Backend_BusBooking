package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.SupportCaseComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupportCaseCommentRepository extends JpaRepository<SupportCaseComment, Long> {
    List<SupportCaseComment> findBySupportCaseSupportCaseIdOrderByCreatedAtAsc(Long caseId);
}
