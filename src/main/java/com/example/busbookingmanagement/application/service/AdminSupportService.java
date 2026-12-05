package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class AdminSupportService {
    private final AdminSupportStore store; private final AuditPort audit;
    @Transactional(readOnly=true) public PageResult<SupportCaseResponse> search(String q,SupportCase.Status status,SupportCase.Priority priority,Long assignee,PageQuery pq){var p=store.search(q,status,priority,assignee,pq);return new PageResult<>(p.content().stream().map(x->response(x,false)).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional(readOnly=true) public SupportCaseResponse get(Long id){return response(store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy yêu cầu hỗ trợ")),true);}
    @Transactional public SupportCaseResponse create(SupportCaseRequest r){User customer=store.findUser(r.customerId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy khách hàng"));User assigned=r.assignedToUserId()==null?null:store.findUser(r.assignedToUserId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy nhân viên"));SupportCase c=SupportCase.builder().caseCode("CS-"+LocalDate.now().toString().replace("-","")+"-"+UUID.randomUUID().toString().substring(0,6).toUpperCase()).customer(customer).assignedTo(assigned).subject(r.subject()).description(r.description()).priority(r.priority()).dueAt(r.dueAt()).status(assigned==null?SupportCase.Status.OPEN:SupportCase.Status.IN_PROGRESS).build();c=store.save(c);audit.record("support.case.create","SupportCase",c.getSupportCaseId().toString(),"customerId="+r.customerId());return response(c,true);}
    @Transactional public SupportCaseResponse status(Long id,SupportCaseStatusRequest r){SupportCase c=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy yêu cầu hỗ trợ"));if(c.getStatus()==SupportCase.Status.CLOSED)throw new ConflictException("Yêu cầu đã đóng");if(r.assignedToUserId()!=null)c.setAssignedTo(store.findUser(r.assignedToUserId()).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy nhân viên")));c.setStatus(r.status());c.setUpdatedAt(Instant.now());if(r.status()==SupportCase.Status.RESOLVED||r.status()==SupportCase.Status.CLOSED)c.setResolvedAt(Instant.now());c=store.save(c);audit.record("support.case.status","SupportCase",id.toString(),"status="+r.status());return response(c,true);}
    @Transactional public SupportCaseResponse comment(Long id,SupportCommentRequest r){SupportCase c=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy yêu cầu hỗ trợ"));User author=currentUser();store.saveComment(SupportCaseComment.builder().supportCase(c).author(author).content(r.content()).internalNote(r.internalNote()).build());c.setUpdatedAt(Instant.now());store.save(c);audit.record("support.case.comment","SupportCase",id.toString(),"internal="+r.internalNote());return response(c,true);}
    private User currentUser(){var a=SecurityContextHolder.getContext().getAuthentication();return a==null?null:store.findUserByEmail(a.getName()).orElse(null);}
    private SupportCaseResponse response(SupportCase c,boolean details){var comments=details?store.comments(c.getSupportCaseId()).stream().map(x->new SupportCaseResponse.Comment(x.getSupportCaseCommentId(),x.getAuthor()==null?null:x.getAuthor().getUserId(),x.getAuthor()==null?"Hệ thống":x.getAuthor().getFullName(),x.getContent(),x.isInternalNote(),x.getCreatedAt())).toList():java.util.List.<SupportCaseResponse.Comment>of();return new SupportCaseResponse(c.getSupportCaseId(),c.getCaseCode(),c.getCustomer().getUserId(),c.getCustomer().getFullName(),c.getAssignedTo()==null?null:c.getAssignedTo().getUserId(),c.getAssignedTo()==null?null:c.getAssignedTo().getFullName(),c.getSubject(),c.getDescription(),c.getPriority(),c.getStatus(),c.getDueAt(),c.getResolvedAt(),c.getCreatedAt(),c.getUpdatedAt(),c.getVersion(),comments);}
}
