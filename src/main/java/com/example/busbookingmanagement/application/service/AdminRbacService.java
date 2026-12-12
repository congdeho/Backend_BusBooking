package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.ResourceNotFoundException;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.application.port.out.RbacStore;
import com.example.busbookingmanagement.application.port.out.PasswordHashPort;
import com.example.busbookingmanagement.domain.model.Permission;
import com.example.busbookingmanagement.domain.model.Role;
import com.example.busbookingmanagement.domain.model.Depot;
import com.example.busbookingmanagement.domain.model.StaffProfile;
import com.example.busbookingmanagement.domain.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.HashSet;
import java.util.Locale;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class AdminRbacService {
    private final RbacStore store;
    private final AuditPort auditPort;
    private final PasswordHashPort passwordHashPort;

    @Transactional(readOnly = true)
    public List<PermissionResponse> permissions() {
        AdminDepotAccess.requireGlobal();
        return store.findActivePermissions().stream().map(p -> new PermissionResponse(p.getPermissionId(), p.getCode(), p.getModule(), p.getAction(), p.getDescription())).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminRoleResponse> roles() {
        AdminDepotAccess.requireGlobal();
        return store.findAllRoles().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminRoleResponse createRole(RoleCreateRequest request) {
        AdminDepotAccess.requireGlobal();
        String name = request.roleName().trim().toUpperCase(java.util.Locale.ROOT);
        if (name.startsWith("ROLE_")) throw new ConflictException("Tiền tố ROLE_ dành cho hệ thống");
        if (store.findRoleByName(name).isPresent()) throw new ConflictException("Tên vai trò đã tồn tại");
        List<Permission> permissions = resolvePermissions(request.permissionCodes());
        Role role = store.saveRole(Role.builder().roleName(name).description(request.description().trim()).build());
        store.replaceRolePermissions(role, permissions);
        auditPort.record("rbac.role.create", "Role", role.getRoleId().toString(), "roleName=" + name + ";permissions=" + request.permissionCodes());
        return toResponse(role);
    }

    @Transactional(readOnly = true)
    public PageResult<AdminStaffResponse> staff(String query, User.Status status, PageQuery pageQuery) {
        AdminDepotAccess.requireGlobal();
        PageResult<User> page = store.searchStaff(query, status, pageQuery);
        List<Long> userIds = page.content().stream().map(User::getUserId).toList();
        Map<Long, List<Role>> rolesByUser = store.findUserRoles(page.content().stream().map(User::getUserId).toList())
                .stream().collect(Collectors.groupingBy(item -> item.getUser().getUserId(),
                        Collectors.mapping(item -> item.getRole(), Collectors.toList())));
        Map<Long, StaffProfile> profilesByUser = store.findStaffProfiles(userIds).stream()
                .collect(Collectors.toMap(profile -> profile.getUser().getUserId(), Function.identity()));
        List<Long> profileIds = profilesByUser.values().stream().map(StaffProfile::getStaffProfileId).toList();
        Map<Long, List<Long>> depotIdsByProfile = store.findStaffDepotScopes(profileIds).stream()
                .collect(Collectors.groupingBy(item -> item.getStaffProfile().getStaffProfileId(),
                        Collectors.mapping(item -> item.getDepot().getDepotId(), Collectors.toList())));
        List<AdminStaffResponse> content = page.content().stream().map(user -> {
            List<Role> roles = rolesByUser.getOrDefault(user.getUserId(), List.of());
            if (roles.isEmpty() && user.getRole() != null) roles = List.of(user.getRole());
            StaffProfile profile = profilesByUser.get(user.getUserId());
            return toStaffResponse(user, profile, depotIdsByProfile.getOrDefault(profile == null ? null : profile.getStaffProfileId(), List.of()), roles);
        }).toList();
        return new PageResult<>(content, page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    @Transactional
    public AdminStaffResponse createStaff(StaffCreateRequest request) {
        AdminDepotAccess.requireGlobal();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String employeeCode = request.employeeCode().trim().toUpperCase(Locale.ROOT);
        if (store.findUserByEmail(email).isPresent()) throw new ConflictException("Email đã được sử dụng");
        if (store.findStaffProfileByEmployeeCode(employeeCode).isPresent()) throw new ConflictException("Mã nhân viên đã tồn tại");

        List<Role> roles = request.roleIds().stream().sorted().map(id -> store.findRole(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò " + id))).toList();
        validateStaffRoles(roles);

        HashSet<Long> requestedDepotIds = new HashSet<>(request.depotIds());
        if (request.primaryDepotId() != null) requestedDepotIds.add(request.primaryDepotId());
        List<Depot> depots = store.findDepots(requestedDepotIds.stream().sorted().toList());
        if (depots.size() != requestedDepotIds.size()) throw new ResourceNotFoundException("Không tìm thấy một hoặc nhiều bãi được chọn");
        if (depots.stream().anyMatch(depot -> depot.getStatus() != Depot.Status.ACTIVE)) {
            throw new ConflictException("Chỉ có thể phân công nhân viên vào bãi đang hoạt động");
        }
        Depot primaryDepot = request.primaryDepotId() == null ? null : depots.stream()
                .filter(depot -> depot.getDepotId().equals(request.primaryDepotId())).findFirst().orElseThrow();

        User user = store.saveUser(User.builder()
                .fullName(request.fullName().trim()).email(email).phone(trimToNull(request.phone()))
                .password(passwordHashPort.encode(request.password())).role(roles.get(0)).status(User.Status.ACTIVE).build());
        store.replaceUserRoles(user, roles);
        StaffProfile profile = store.saveStaffProfile(StaffProfile.builder().user(user).employeeCode(employeeCode)
                .jobTitle(trimToNull(request.jobTitle())).primaryDepot(primaryDepot).status(StaffProfile.Status.ACTIVE).build());
        store.saveStaffDepotScopes(profile, depots);
        auditPort.record("rbac.staff.create", "User", user.getUserId().toString(),
                "employeeCode=" + employeeCode + ";roleIds=" + request.roleIds() + ";depotIds=" + requestedDepotIds);
        return toStaffResponse(user, profile, depots.stream().map(Depot::getDepotId).sorted().toList(), roles);
    }

    @Transactional
    public AdminRoleResponse updateRolePermissions(Long roleId, RolePermissionUpdateRequest request) {
        AdminDepotAccess.requireGlobal();
        Role role = store.findRole(roleId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò"));
        if ("SUPER_ADMIN".equals(role.getRoleName())) throw new ConflictException("Không thể thay đổi quyền của Quản trị tối cao");
        List<Permission> permissions = resolvePermissions(request.permissionCodes());
        store.replaceRolePermissions(role, permissions);
        auditPort.record("rbac.role-permissions.update", "Role", roleId.toString(), "permissions=" + request.permissionCodes());
        return toResponse(role);
    }

    @Transactional
    public void updateUserRoles(Long userId, UserRoleUpdateRequest request) {
        AdminDepotAccess.requireGlobal();
        var user = store.findUser(userId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        List<Role> roles = request.roleIds().stream().map(id -> store.findRole(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò " + id))).toList();
        validateStaffRoles(roles);
        boolean wasSuperAdmin = store.findUserRoles(List.of(userId)).stream()
                .anyMatch(item -> "SUPER_ADMIN".equals(item.getRole().getRoleName()))
                || (user.getRole() != null && "SUPER_ADMIN".equals(user.getRole().getRoleName()));
        if (wasSuperAdmin && roles.stream().noneMatch(role -> "SUPER_ADMIN".equals(role.getRoleName()))) {
            throw new ConflictException("Không thể gỡ vai trò quản trị tối cao");
        }
        store.replaceUserRoles(user, roles);
        auditPort.record("rbac.user-roles.update", "User", userId.toString(), "roleIds=" + request.roleIds());
    }

    private void validateStaffRoles(List<Role> roles) {
        if (roles.stream().anyMatch(role -> "CUSTOMER".equals(role.getRoleName())
                || role.getRoleName().startsWith("ROLE_"))) {
            throw new ConflictException("Vai trò này không thể gán cho nhân viên");
        }
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (roles.stream().anyMatch(role -> "SUPER_ADMIN".equals(role.getRoleName()))
                && (auth == null || auth.getAuthorities().stream().noneMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority())))) {
            throw new org.springframework.security.access.AccessDeniedException("Chỉ quản trị tối cao được gán vai trò này");
        }
    }

    private AdminRoleResponse toResponse(Role role) {
        List<String> permissions = store.findRolePermissions(role.getRoleId()).stream().map(item -> item.getPermission().getCode()).sorted().toList();
        return new AdminRoleResponse(role.getRoleId(), role.getRoleName(), role.getDescription(), permissions);
    }

    private List<Permission> resolvePermissions(java.util.Set<String> codes) {
        return codes.stream().sorted().map(code -> store.findPermission(code)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy permission " + code))).toList();
    }

    private AdminStaffResponse toStaffResponse(User user, StaffProfile profile, List<Long> depotIds, List<Role> roles) {
        Depot primaryDepot = profile == null ? null : profile.getPrimaryDepot();
        return new AdminStaffResponse(user.getUserId(), profile == null ? null : profile.getEmployeeCode(),
                user.getFullName(), user.getEmail(), user.getPhone(), user.getStatus(),
                profile == null ? null : profile.getJobTitle(), primaryDepot == null ? null : primaryDepot.getDepotId(),
                primaryDepot == null ? null : primaryDepot.getName(), depotIds.stream().sorted().toList(),
                roles.stream().map(Role::getRoleId).sorted().toList(), roles.stream().map(Role::getRoleName).sorted().toList());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
