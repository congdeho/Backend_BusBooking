package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.CustomerNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CustomerNoteRepository extends JpaRepository<CustomerNote, Long> { List<CustomerNote> findByUserUserIdOrderByCreatedAtDesc(Long userId); }
