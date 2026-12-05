package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    java.util.Optional<RolePermission> findByRoleRoleIdAndPermissionPermissionId(Long roleId, Long permissionId);
    @Query("select distinct rp.permission.code from RolePermission rp where rp.role.roleId in :roleIds and rp.permission.active = true")
    List<String> findPermissionCodesByRoleIds(@Param("roleIds") List<Long> roleIds);
    @Query("select rp from RolePermission rp join fetch rp.permission where rp.role.roleId = :roleId")
    List<RolePermission> findWithPermissionByRoleId(@Param("roleId") Long roleId);
    void deleteByRoleRoleId(Long roleId);
}
