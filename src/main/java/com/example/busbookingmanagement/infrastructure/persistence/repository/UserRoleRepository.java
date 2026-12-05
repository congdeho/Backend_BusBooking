package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    @Query("select ur from UserRole ur join fetch ur.role where ur.user.userId = :userId")
    List<UserRole> findWithRoleByUserId(@Param("userId") Long userId);
    @Query("select ur from UserRole ur join fetch ur.role where ur.user.userId in :userIds")
    List<UserRole> findWithRoleByUserIds(@Param("userIds") List<Long> userIds);
    void deleteByUserUserId(Long userId);
}
