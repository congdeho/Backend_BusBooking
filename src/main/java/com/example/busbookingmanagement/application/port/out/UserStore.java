package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.domain.model.User;

import java.util.List;
import java.util.Optional;

public interface UserStore {
    List<User> findAll();
    Optional<User> findById(Long id);
    User save(User user);
    void deleteById(Long id);
}
