package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.CustomerTagAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CustomerTagAssignmentRepository extends JpaRepository<CustomerTagAssignment, Long> {
    List<CustomerTagAssignment> findByUserUserIdOrderByAssignedAtAsc(Long userId);
    boolean existsByUserUserIdAndTagCustomerTagId(Long userId, Long tagId);
}
