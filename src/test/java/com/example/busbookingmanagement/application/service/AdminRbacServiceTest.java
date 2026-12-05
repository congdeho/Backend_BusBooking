package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.PageQuery;
import com.example.busbookingmanagement.application.common.PageResult;
import com.example.busbookingmanagement.application.port.out.AuditPort;
import com.example.busbookingmanagement.application.port.out.RbacStore;
import com.example.busbookingmanagement.application.dto.admin.RoleCreateRequest;
import com.example.busbookingmanagement.application.dto.admin.RolePermissionUpdateRequest;
import com.example.busbookingmanagement.application.dto.admin.StaffCreateRequest;
import com.example.busbookingmanagement.application.exception.ConflictException;
import com.example.busbookingmanagement.domain.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminRbacServiceTest {
    @Test
    void staffReturnsEveryAssignedRoleWithoutExposingEntities() {
        Role dispatcher = Role.builder().roleId(3L).roleName("DISPATCHER").build();
        Role cashier = Role.builder().roleId(5L).roleName("CASHIER").build();
        User user = User.builder().userId(11L).fullName("Nguyen Van A").email("staff@example.com")
                .status(User.Status.ACTIVE).build();
        FakeStore store = new FakeStore(new PageResult<>(List.of(user), 0, 20, 1, 1), List.of(
                UserRole.builder().user(user).role(dispatcher).build(),
                UserRole.builder().user(user).role(cashier).build()
        ));

        var result = new AdminRbacService(store, new NoopAudit(), raw -> "encoded:" + raw).staff("Nguyen", User.Status.ACTIVE,
                new PageQuery(0, 20, "userId", false));

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).singleElement().satisfies(staff -> {
            assertThat(staff.userId()).isEqualTo(11L);
            assertThat(staff.roleIds()).containsExactly(3L, 5L);
            assertThat(staff.roleNames()).containsExactly("CASHIER", "DISPATCHER");
        });
    }

    @Test
    void staffFallsBackToLegacyRoleDuringMigration() {
        Role admin = Role.builder().roleId(1L).roleName("ADMIN").build();
        User user = User.builder().userId(1L).fullName("Admin").email("admin@example.com")
                .status(User.Status.ACTIVE).role(admin).build();
        FakeStore store = new FakeStore(new PageResult<>(List.of(user), 0, 20, 1, 1), List.of());

        var result = new AdminRbacService(store, new NoopAudit(), raw -> "encoded:" + raw).staff(null, null,
                new PageQuery(0, 20, "userId", false));

        assertThat(result.content().get(0).roleNames()).containsExactly("ADMIN");
    }

    @Test
    void createRoleNormalizesNameAssignsPermissionsAndAudits() {
        CapturingStore store = new CapturingStore();
        CapturingAudit audit = new CapturingAudit();

        var result = new AdminRbacService(store, audit, raw -> "encoded:" + raw).createRole(
                new RoleCreateRequest("CUSTOM_DISPATCH", "Điều hành tùy chỉnh", Set.of("trip.read")));

        assertThat(result.roleName()).isEqualTo("CUSTOM_DISPATCH");
        assertThat(result.permissions()).containsExactly("trip.read");
        assertThat(store.savedRole.getDescription()).isEqualTo("Điều hành tùy chỉnh");
        assertThat(audit.action).isEqualTo("rbac.role.create");
    }

    @Test
    void superAdminPermissionsCannotBeReducedThroughApi() {
        CapturingStore store = new CapturingStore();
        store.roleToFind = Role.builder().roleId(1L).roleName("SUPER_ADMIN").build();

        assertThatThrownBy(() -> new AdminRbacService(store, new NoopAudit(), raw -> "encoded:" + raw)
                .updateRolePermissions(1L, new RolePermissionUpdateRequest(Set.of())))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Quản trị tối cao");
    }

    @Test
    void createStaffCreatesProfileRolesDepotScopeAndHashedPassword() {
        CapturingStore store = new CapturingStore();
        store.roleToFind = Role.builder().roleId(3L).roleName("DISPATCHER").build();
        store.depots = List.of(Depot.builder().depotId(7L).code("SG").name("Bãi Sài Gòn").status(Depot.Status.ACTIVE).build());
        CapturingAudit audit = new CapturingAudit();

        var result = new AdminRbacService(store, audit, raw -> "hashed:" + raw).createStaff(
                new StaffCreateRequest("Nguyễn Văn An", "AN@EXAMPLE.COM", "0901234567", "temporary123",
                        "nv-001", "Điều hành viên", 7L, Set.of(7L), Set.of(3L)));

        assertThat(result.employeeCode()).isEqualTo("NV-001");
        assertThat(result.primaryDepotName()).isEqualTo("Bãi Sài Gòn");
        assertThat(result.roleNames()).containsExactly("DISPATCHER");
        assertThat(store.savedUser.getEmail()).isEqualTo("an@example.com");
        assertThat(store.savedUser.getPassword()).isEqualTo("hashed:temporary123");
        assertThat(store.savedScopes).containsExactly(7L);
        assertThat(audit.action).isEqualTo("rbac.staff.create");
    }

    private record FakeStore(PageResult<User> staffPage, List<UserRole> userRoles) implements RbacStore {
        public List<Role> findAllRoles() { return List.of(); }
        public Optional<Role> findRole(Long id) { return Optional.empty(); }
        public Optional<Role> findRoleByName(String name) { return Optional.empty(); }
        public Role saveRole(Role role) { return role; }
        public List<Permission> findActivePermissions() { return List.of(); }
        public Optional<Permission> findPermission(String code) { return Optional.empty(); }
        public List<RolePermission> findRolePermissions(Long roleId) { return List.of(); }
        public PageResult<User> searchStaff(String query, User.Status status, PageQuery pageQuery) { return staffPage; }
        public List<UserRole> findUserRoles(List<Long> userIds) { return userRoles; }
        public List<StaffProfile> findStaffProfiles(List<Long> userIds) { return List.of(); }
        public List<StaffDepotScope> findStaffDepotScopes(List<Long> profileIds) { return List.of(); }
        public Optional<User> findUserByEmail(String email) { return Optional.empty(); }
        public User saveUser(User user) { return user; }
        public Optional<StaffProfile> findStaffProfileByEmployeeCode(String employeeCode) { return Optional.empty(); }
        public StaffProfile saveStaffProfile(StaffProfile profile) { return profile; }
        public List<Depot> findDepots(List<Long> depotIds) { return List.of(); }
        public void saveStaffDepotScopes(StaffProfile profile, List<Depot> depots) { }
        public void replaceRolePermissions(Role role, List<Permission> permissions) { }
        public Optional<User> findUser(Long id) { return Optional.empty(); }
        public void replaceUserRoles(User user, List<Role> roles) { }
    }

    private static class CapturingStore implements RbacStore {
        private Role savedRole;
        private Role roleToFind;
        private User savedUser;
        private List<Depot> depots = List.of();
        private List<Long> savedScopes = List.of();
        private final Permission permission = Permission.builder().permissionId(8L).code("trip.read").module("trip").action("read").active(true).build();
        public List<Role> findAllRoles() { return List.of(); }
        public Optional<Role> findRole(Long id) { return Optional.ofNullable(roleToFind); }
        public Optional<Role> findRoleByName(String name) { return Optional.empty(); }
        public Role saveRole(Role role) { role.setRoleId(99L); savedRole = role; return role; }
        public List<Permission> findActivePermissions() { return List.of(permission); }
        public Optional<Permission> findPermission(String code) { return "trip.read".equals(code) ? Optional.of(permission) : Optional.empty(); }
        public List<RolePermission> findRolePermissions(Long roleId) { return savedRole == null ? List.of() : List.of(RolePermission.builder().role(savedRole).permission(permission).build()); }
        public PageResult<User> searchStaff(String query, User.Status status, PageQuery pageQuery) { return new PageResult<>(List.of(), 0, 20, 0, 0); }
        public List<UserRole> findUserRoles(List<Long> userIds) { return List.of(); }
        public List<StaffProfile> findStaffProfiles(List<Long> userIds) { return List.of(); }
        public List<StaffDepotScope> findStaffDepotScopes(List<Long> profileIds) { return List.of(); }
        public Optional<User> findUserByEmail(String email) { return Optional.empty(); }
        public User saveUser(User user) { user.setUserId(101L); savedUser = user; return user; }
        public Optional<StaffProfile> findStaffProfileByEmployeeCode(String employeeCode) { return Optional.empty(); }
        public StaffProfile saveStaffProfile(StaffProfile profile) { profile.setStaffProfileId(202L); return profile; }
        public List<Depot> findDepots(List<Long> depotIds) { return depots.stream().filter(depot -> depotIds.contains(depot.getDepotId())).toList(); }
        public void saveStaffDepotScopes(StaffProfile profile, List<Depot> depots) { savedScopes = depots.stream().map(Depot::getDepotId).toList(); }
        public void replaceRolePermissions(Role role, List<Permission> permissions) { }
        public Optional<User> findUser(Long id) { return Optional.empty(); }
        public void replaceUserRoles(User user, List<Role> roles) { }
    }

    private static class CapturingAudit extends NoopAudit {
        private String action;
        @Override public void record(String action, String resourceType, String resourceId, String details) { this.action = action; }
    }

    private static class NoopAudit implements AuditPort {
        public void record(String action, String resourceType, String resourceId, String details) { }
        public PageResult<AuditLog> search(String action, String resourceType, Long actorUserId, PageQuery pageQuery) {
            return new PageResult<>(List.of(), 0, pageQuery.size(), 0, 0);
        }
    }
}
