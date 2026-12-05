package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.CustomerTag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CustomerTagRepository extends JpaRepository<CustomerTag, Long> { Optional<CustomerTag> findByCodeIgnoreCase(String code); }
