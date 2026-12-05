package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.port.out.RbacStore;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RbacStoreAdapter implements RbacStore {
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final StaffDepotScopeRepository staffDepotScopeRepository;
    private final DepotRepository depotRepository;

    public List<Role> findAllRoles() { return roleRepository.findAll(); }
    public Optional<Role> findRole(Long id) { return roleRepository.findById(id); }
    public Optional<Role> findRoleByName(String name) { return roleRepository.findByRoleName(name); }
    public Role saveRole(Role role) { return roleRepository.save(role); }
    public List<Permission> findActivePermissions() { return permissionRepository.findByActiveTrueOrderByModuleAscActionAsc(); }
    public Optional<Permission> findPermission(String code) { return permissionRepository.findByCode(code); }
    public List<RolePermission> findRolePermissions(Long roleId) { return rolePermissionRepository.findWithPermissionByRoleId(roleId); }
    public Optional<User> findUser(Long id) { return userRepository.findById(id); }
    public Optional<User> findUserByEmail(String email) { return userRepository.findByEmail(email); }
    public User saveUser(User user) { return userRepository.save(user); }
    public Optional<StaffProfile> findStaffProfileByEmployeeCode(String employeeCode) { return staffProfileRepository.findByEmployeeCode(employeeCode); }
    public StaffProfile saveStaffProfile(StaffProfile profile) { return staffProfileRepository.save(profile); }
    public List<StaffProfile> findStaffProfiles(List<Long> userIds) { return userIds.isEmpty() ? List.of() : staffProfileRepository.findWithPrimaryDepotByUserIds(userIds); }
    public List<StaffDepotScope> findStaffDepotScopes(List<Long> profileIds) { return profileIds.isEmpty() ? List.of() : staffDepotScopeRepository.findWithDepotByProfileIds(profileIds); }
    public List<Depot> findDepots(List<Long> depotIds) { return depotIds.isEmpty() ? List.of() : depotRepository.findAllById(depotIds); }
    public void saveStaffDepotScopes(StaffProfile profile, List<Depot> depots) {
        staffDepotScopeRepository.saveAll(depots.stream().map(depot -> StaffDepotScope.builder().staffProfile(profile).depot(depot).build()).toList());
    }

    public PageResult<User> searchStaff(String query, User.Status status, PageQuery pageQuery) {
        String sortBy = switch (pageQuery.sortBy()) {
            case "fullName", "email", "status" -> pageQuery.sortBy();
            default -> "userId";
        };
        Sort.Direction direction = pageQuery.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        var page = userRepository.findAll((root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            var roleSubquery = criteriaQuery.subquery(Long.class);
            var userRole = roleSubquery.from(UserRole.class);
            roleSubquery.select(userRole.get("user").get("userId"))
                    .where(cb.notEqual(userRole.get("role").get("roleName"), "CUSTOMER"));
            predicates.add(cb.or(
                    cb.and(cb.isNotNull(root.get("role")), cb.notEqual(root.get("role").get("roleName"), "CUSTOMER")),
                    root.get("userId").in(roleSubquery)
            ));
            if (query != null && !query.isBlank()) {
                String value = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                var profileSubquery = criteriaQuery.subquery(Long.class);
                var staffProfile = profileSubquery.from(StaffProfile.class);
                profileSubquery.select(staffProfile.get("user").get("userId"))
                        .where(cb.like(cb.lower(staffProfile.get("employeeCode")), value));
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), value),
                        cb.like(cb.lower(root.get("email")), value),
                        cb.like(cb.lower(root.get("phone")), value),
                        root.get("userId").in(profileSubquery)
                ));
            }
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(Predicate[]::new));
        }, PageRequest.of(pageQuery.page(), pageQuery.size(), Sort.by(direction, sortBy)));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    public List<UserRole> findUserRoles(List<Long> userIds) {
        return userIds.isEmpty() ? List.of() : userRoleRepository.findWithRoleByUserIds(userIds);
    }

    public void replaceRolePermissions(Role role, List<Permission> permissions) {
        rolePermissionRepository.deleteByRoleRoleId(role.getRoleId());
        rolePermissionRepository.flush();
        rolePermissionRepository.saveAll(permissions.stream().map(permission -> RolePermission.builder().role(role).permission(permission).build()).toList());
    }

    public void replaceUserRoles(User user, List<Role> roles) {
        userRoleRepository.deleteByUserUserId(user.getUserId());
        userRoleRepository.flush();
        userRoleRepository.saveAll(roles.stream().map(role -> UserRole.builder().user(user).role(role).build()).toList());
    }
}
