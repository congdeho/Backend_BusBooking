package com.example.busbookingmanagement.config;

import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.List;
import java.time.*;

/** Safe local-only seed. It is never loaded in the default/production profile. */
@Component
@Profile({"demo", "mysql-demo"})
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {
    private final RoleRepository roles;
    private final UserRepository users;
    private final PermissionRepository permissions;
    private final RolePermissionRepository rolePermissions;
    private final CustomerProfileRepository customerProfiles;
    private final CustomerNoteRepository customerNotes;
    private final CustomerTagRepository customerTags;
    private final CustomerTagAssignmentRepository customerTagAssignments;
    private final CustomerConsentRepository customerConsents;
    private final SupportCaseRepository supportCases;
    private final SupportCaseCommentRepository supportCaseComments;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Role admin = roles.findByRoleName("ADMIN").orElseGet(() -> roles.save(Role.builder()
                .roleName("ADMIN").description("Local demo administrator").build()));
        User user = users.findByEmail("admin@busbooking.local").orElseGet(() -> users.save(User.builder()
                .fullName("Demo Administrator").email("admin@busbooking.local")
                .password(passwordEncoder.encode("admin123")).role(admin).status(User.Status.ACTIVE).build()));
        List<String> codes = List.of("dashboard.read", "depot.read", "depot.create", "depot.update", "fleet.read", "fleet.manage",
                "maintenance.read", "maintenance.manage", "driver.read", "driver.manage", "driver.schedule.manage",
                "route.read", "route.manage", "trip.read", "trip.create", "trip.update", "trip.cancel",
                "trip.inventory.read", "trip.inventory.manage", "booking.read", "booking.manage", "booking.counter.create",
                "ticket.read", "ticket.issue", "ticket.scan", "trip.manifest.read", "customer.read", "customer.manage",
                "customer.pii.read", "customer.export", "audit.read", "rbac.read", "rbac.manage",
                "promotion.read", "promotion.manage", "finance.read", "finance.refund", "finance.reconcile",
                "support.read", "support.manage", "report.read", "report.export", "settings.read", "settings.manage");
        for (String code : codes) {
            Permission permission = permissions.findByCode(code).orElseGet(() -> permissions.save(Permission.builder()
                    .code(code).module(code.substring(0, code.indexOf('.'))).action(code.substring(code.indexOf('.') + 1))
                    .description("Demo permission").active(true).build()));
            if (rolePermissions.findByRoleRoleIdAndPermissionPermissionId(admin.getRoleId(), permission.getPermissionId()).isEmpty()) {
                rolePermissions.save(RolePermission.builder().role(admin).permission(permission).build());
            }
        }
        seedCustomers(user);
        seedSupportCases(user);
    }

    private void seedSupportCases(User actor) {
        User lan = users.findByEmail("lan.anh@example.com").orElseThrow();
        User hoang = users.findByEmail("hoang.le@example.com").orElseThrow();

        SupportCase boarding = supportCases.findByCaseCode("SUP-DEMO-001").orElseGet(() -> supportCases.save(SupportCase.builder()
                .caseCode("SUP-DEMO-001")
                .customer(lan)
                .assignedTo(actor)
                .subject("Cần hỗ trợ đổi điểm đón")
                .description("Khách muốn đổi sang điểm đón Bến xe Miền Đông mới cho chuyến sắp tới.")
                .priority(SupportCase.Priority.HIGH)
                .status(SupportCase.Status.IN_PROGRESS)
                .dueAt(Instant.now().plus(Duration.ofHours(6)))
                .build()));
        if (supportCaseComments.findBySupportCaseSupportCaseIdOrderByCreatedAtAsc(boarding.getSupportCaseId()).isEmpty()) {
            supportCaseComments.save(SupportCaseComment.builder()
                    .supportCase(boarding).author(actor)
                    .content("Đã kiểm tra booking, đang chờ điều hành xác nhận điểm đón còn chỗ.")
                    .internalNote(true).build());
        }

        SupportCase invoice = supportCases.findByCaseCode("SUP-DEMO-002").orElseGet(() -> supportCases.save(SupportCase.builder()
                .caseCode("SUP-DEMO-002")
                .customer(hoang)
                .subject("Yêu cầu gửi lại hóa đơn")
                .description("Khách chưa nhận được email hóa đơn sau khi thanh toán tại quầy.")
                .priority(SupportCase.Priority.NORMAL)
                .status(SupportCase.Status.WAITING_CUSTOMER)
                .dueAt(Instant.now().plus(Duration.ofDays(1)))
                .build()));
        if (supportCaseComments.findBySupportCaseSupportCaseIdOrderByCreatedAtAsc(invoice.getSupportCaseId()).isEmpty()) {
            supportCaseComments.save(SupportCaseComment.builder()
                    .supportCase(invoice).author(actor)
                    .content("Đã gửi lại hóa đơn; vui lòng xác nhận sau khi khách kiểm tra hộp thư rác.")
                    .internalNote(false).build());
        }
    }

    private void seedCustomers(User actor) {
        Role customerRole = roles.findByRoleName("CUSTOMER").orElseGet(() -> roles.save(Role.builder().roleName("CUSTOMER").description("Customer").build()));
        User lan = customer("lan.anh@example.com", "Nguyễn Lan Anh", "0901234567", User.Status.ACTIVE, customerRole);
        User minh = customer("minh.tran@example.com", "Trần Quốc Minh", "0912345678", User.Status.INACTIVE, customerRole);
        User hoang = customer("hoang.le@example.com", "Lê Gia Hoàng", "0987654321", User.Status.ACTIVE, customerRole);
        profile(lan, LocalDate.of(1993, 4, 12), "FEMALE", "Quận 3, TP.HCM", false, null);
        profile(minh, LocalDate.of(1988, 9, 23), "MALE", "Thủ Đức, TP.HCM", true, "Nhiều lần đặt vé không thanh toán");
        profile(hoang, LocalDate.of(1997, 1, 8), "MALE", "Biên Hòa, Đồng Nai", false, null);
        if (customerNotes.findByUserUserIdOrderByCreatedAtDesc(lan.getUserId()).isEmpty()) {
            customerNotes.save(CustomerNote.builder().user(lan).createdByUserId(actor.getUserId()).content("Khách thường chọn ghế đầu và cần nhắc trước giờ khởi hành.").build());
        }
        CustomerTag vip = customerTags.findByCodeIgnoreCase("VIP").orElseGet(() -> customerTags.save(CustomerTag.builder().code("VIP").name("Khách VIP").color("#722ed1").build()));
        if (!customerTagAssignments.existsByUserUserIdAndTagCustomerTagId(lan.getUserId(), vip.getCustomerTagId())) {
            customerTagAssignments.save(CustomerTagAssignment.builder().user(lan).tag(vip).build());
        }
        if (customerConsents.findByUserUserIdAndType(lan.getUserId(), CustomerConsent.Type.MARKETING_EMAIL).isEmpty()) {
            customerConsents.save(CustomerConsent.builder().user(lan).type(CustomerConsent.Type.MARKETING_EMAIL).granted(true).source("DEMO").policyVersion("v1").capturedAt(Instant.now()).build());
        }
    }

    private User customer(String email, String name, String phone, User.Status status, Role role) {
        return users.findByEmail(email).orElseGet(() -> users.save(User.builder().fullName(name).email(email)
                .phone(phone).password(passwordEncoder.encode("demo1234")).role(role).status(status).build()));
    }

    private void profile(User user, LocalDate birth, String gender, String address, boolean blacklisted, String reason) {
        if (customerProfiles.findByUserUserId(user.getUserId()).isEmpty()) {
            customerProfiles.save(CustomerProfile.builder().user(user).dateOfBirth(birth).gender(gender).address(address)
                    .blacklisted(blacklisted).blacklistReason(reason).build());
        }
    }
}
