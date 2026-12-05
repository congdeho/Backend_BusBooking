package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminSettingsStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component @RequiredArgsConstructor
public class AdminSettingsStoreAdapter implements AdminSettingsStore {
    private final SystemSettingRepository settings; private final UserRepository users;
    public PageResult<SystemSetting> search(String q,String category,PageQuery pq){var page=settings.findAll((r,c,b)->{List<Predicate>x=new ArrayList<>();if(category!=null&&!category.isBlank())x.add(b.equal(r.get("category"),category));if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase(Locale.ROOT)+"%";x.add(b.or(b.like(b.lower(r.get("key")),v),b.like(b.lower(r.get("description")),v)));}return b.and(x.toArray(Predicate[]::new));},PageRequest.of(pq.page(),pq.size(),Sort.by("category").and(Sort.by("key"))));return new PageResult<>(page.getContent(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());}
    public Optional<SystemSetting> find(Long id){return settings.findById(id);} public SystemSetting save(SystemSetting s){return settings.save(s);} public Optional<User> findUserByEmail(String email){return users.findByEmail(email);}
}
