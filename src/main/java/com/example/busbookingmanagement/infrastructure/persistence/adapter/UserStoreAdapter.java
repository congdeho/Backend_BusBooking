package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.port.out.UserStore;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserStoreAdapter implements UserStore {
    private final UserRepository repository;

    public List<User> findAll() { return repository.findAll(); }
    public Optional<User> findById(Long id) { return repository.findById(id); }
    public User save(User user) { return repository.save(user); }
    public void deleteById(Long id) { repository.deleteById(id); }
}
