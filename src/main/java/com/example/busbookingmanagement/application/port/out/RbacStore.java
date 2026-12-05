package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.domain.model.*;

import java.util.List;
import java.util.Optional;

public interface RbacStore {
    List<Role> findAllRoles();
    Optional<Role> findRole(Long id);
    Optional<Role> findRoleByName(String name);
    Role saveRole(Role role);
    List<Permission> findActivePermissions();
    Optional<Permission> findPermission(String code);
    List<RolePermission> findRolePermissions(Long roleId);
    PageResult<User> searchStaff(String query, User.Status status, PageQuery pageQuery);
    List<UserRole> findUserRoles(List<Long> userIds);
    void replaceRolePermissions(Role role, List<Permission> permissions);
    Optional<User> findUser(Long id);
    Optional<User> findUserByEmail(String email);
    User saveUser(User user);
    Optional<StaffProfile> findStaffProfileByEmployeeCode(String employeeCode);
    StaffProfile saveStaffProfile(StaffProfile profile);
    List<StaffProfile> findStaffProfiles(List<Long> userIds);
    List<StaffDepotScope> findStaffDepotScopes(List<Long> staffProfileIds);
    List<Depot> findDepots(List<Long> depotIds);
    void saveStaffDepotScopes(StaffProfile profile, List<Depot> depots);
    void replaceUserRoles(User user, List<Role> roles);
}
