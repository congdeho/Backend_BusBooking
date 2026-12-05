package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.util.*;

public interface AdminSupportStore {
    PageResult<SupportCase> search(String query, SupportCase.Status status, SupportCase.Priority priority, Long assigneeId, PageQuery pageQuery);
    Optional<SupportCase> find(Long id);
    SupportCase save(SupportCase supportCase);
    Optional<User> findUser(Long id);
    Optional<User> findUserByEmail(String email);
    SupportCaseComment saveComment(SupportCaseComment comment);
    List<SupportCaseComment> comments(Long caseId);
}
