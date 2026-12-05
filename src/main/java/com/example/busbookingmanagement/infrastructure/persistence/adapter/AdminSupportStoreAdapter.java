package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminSupportStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminSupportStoreAdapter implements AdminSupportStore {
    private final SupportCaseRepository cases; private final SupportCaseCommentRepository comments; private final UserRepository users;
    public PageResult<SupportCase> search(String q,SupportCase.Status status,SupportCase.Priority priority,Long assigneeId,PageQuery pq){var page=cases.findAll((r,c,b)->{List<Predicate>x=new ArrayList<>();if(status!=null)x.add(b.equal(r.get("status"),status));if(priority!=null)x.add(b.equal(r.get("priority"),priority));if(assigneeId!=null)x.add(b.equal(r.get("assignedTo").get("userId"),assigneeId));if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(b.or(b.like(b.lower(r.get("caseCode")),v),b.like(b.lower(r.get("subject")),v),b.like(b.lower(r.get("customer").get("fullName")),v)));}return b.and(x.toArray(Predicate[]::new));},PageRequest.of(pq.page(),pq.size(),Sort.by(Sort.Direction.DESC,"updatedAt")));return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());}
    public Optional<SupportCase> find(Long id){return cases.findById(id);} public SupportCase save(SupportCase c){return cases.save(c);} public Optional<User> findUser(Long id){return users.findById(id);} public Optional<User> findUserByEmail(String email){return users.findByEmail(email);} public SupportCaseComment saveComment(SupportCaseComment c){return comments.save(c);} public List<SupportCaseComment> comments(Long id){return comments.findBySupportCaseSupportCaseIdOrderByCreatedAtAsc(id);}
}
