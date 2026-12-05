package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.SystemSetting;
import com.example.busbookingmanagement.domain.model.User;
import java.util.Optional;

public interface AdminSettingsStore {
    PageResult<SystemSetting> search(String query, String category, PageQuery pageQuery);
    Optional<SystemSetting> find(Long id);
    SystemSetting save(SystemSetting setting);
    Optional<User> findUserByEmail(String email);
}
