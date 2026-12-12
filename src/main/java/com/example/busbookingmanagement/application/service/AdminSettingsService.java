package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service @RequiredArgsConstructor
public class AdminSettingsService {
    private final AdminSettingsStore store; private final AuditPort audit;
    @Transactional(readOnly=true) public PageResult<SystemSettingResponse> search(String q,String category,PageQuery pq){AdminDepotAccess.requireGlobal();var p=store.search(q,category,pq);return new PageResult<>(p.content().stream().map(this::response).toList(),p.page(),p.size(),p.totalElements(),p.totalPages());}
    @Transactional public SystemSettingResponse update(Long id,SystemSettingRequest r){AdminDepotAccess.requireGlobal();SystemSetting s=store.find(id).orElseThrow(()->new ResourceNotFoundException("Không tìm thấy cấu hình"));if(!(s.isSensitive()&&"********".equals(r.value())))s.setValue(r.value());s.setUpdatedAt(Instant.now());s.setUpdatedByUserId(actor());s=store.save(s);audit.record("settings.update","SystemSetting",id.toString(),"key="+s.getKey());return response(s);}
    private Long actor(){var a=SecurityContextHolder.getContext().getAuthentication();return a==null?null:store.findUserByEmail(a.getName()).map(User::getUserId).orElse(null);}
    private SystemSettingResponse response(SystemSetting s){return new SystemSettingResponse(s.getSettingId(),s.getKey(),s.isSensitive()?"********":s.getValue(),s.getCategory(),s.getDescription(),s.isSensitive(),s.getUpdatedAt(),s.getUpdatedByUserId(),s.getVersion());}
}
