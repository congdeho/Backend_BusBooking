package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.*;
import com.example.busbookingmanagement.application.exception.*;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminCustomerService {
    private final AdminCustomerPort store;
    private final AuditPort audit;

    @Transactional(readOnly = true)
    public PageResult<AdminCustomerSummaryResponse> search(String q, User.Status status, PageQuery query) {
        PageResult<User> page = store.search(q, status, query);
        List<Long> ids = page.content().stream().map(User::getUserId).toList();
        var stats = store.stats(ids);
        var profiles = store.profiles(ids);
        boolean pii = canReadPii();
        return new PageResult<>(page.content().stream().map(user -> summary(user, profiles.get(user.getUserId()), stats.get(user.getUserId()), pii)).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    @Transactional
    public AdminCustomerDetailResponse get(Long id) {
        User user = customer(id);
        boolean pii = canReadPii();
        if (pii) audit.record("customer.pii.view", "Customer", id.toString(), "source=admin-detail");
        return detail(user, pii);
    }

    @Transactional
    public AdminCustomerDetailResponse update(Long id, CustomerProfileUpdateRequest request) {
        User user = customer(id);
        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));
        store.saveUser(user);
        CustomerProfile profile = profile(user);
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setGender(blankToNull(request.gender()));
        profile.setAddress(blankToNull(request.address()));
        store.saveProfile(profile);
        audit.record("customer.update", "Customer", id.toString(), "profileUpdated=true");
        return detail(user, canReadPii());
    }

    @Transactional
    public AdminCustomerDetailResponse blacklist(Long id, CustomerBlacklistRequest request) {
        User user = customer(id);
        CustomerProfile profile = profile(user);
        profile.setBlacklisted(request.blacklisted());
        profile.setBlacklistReason(request.blacklisted() ? request.reason().trim() : null);
        profile.setBlacklistedUntil(request.blacklisted() ? request.until() : null);
        store.saveProfile(profile);
        audit.record(request.blacklisted() ? "customer.blacklist" : "customer.blacklist.remove", "Customer", id.toString(),
                "until=" + Objects.toString(request.until(), "") + ";reason=" + safe(request.reason()));
        return detail(user, canReadPii());
    }

    @Transactional
    public AdminCustomerDetailResponse changeStatus(Long id, CustomerStatusRequest request) {
        User user = customer(id);
        user.setStatus(request.status());
        store.saveUser(user);
        audit.record(request.status() == User.Status.ACTIVE ? "customer.account.unlock" : "customer.account.lock", "Customer", id.toString(), "reason=" + safe(request.reason()));
        return detail(user, canReadPii());
    }

    @Transactional
    public AdminCustomerDetailResponse addNote(Long id, CustomerNoteRequest request) {
        User user = customer(id);
        store.saveNote(CustomerNote.builder().user(user).content(request.content().trim()).createdByUserId(actorId()).build());
        audit.record("customer.note.create", "Customer", id.toString(), "noteAdded=true");
        return detail(user, canReadPii());
    }

    @Transactional
    public AdminCustomerDetailResponse addTag(Long id, CustomerTagRequest request) {
        User user = customer(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        CustomerTag tag = store.findTag(code).orElseGet(() -> store.saveTag(CustomerTag.builder().code(code).name(request.name().trim()).color(request.color()).build()));
        if (!store.hasTag(id, tag.getCustomerTagId())) store.saveTagAssignment(CustomerTagAssignment.builder().user(user).tag(tag).build());
        audit.record("customer.tag.assign", "Customer", id.toString(), "tag=" + code);
        return detail(user, canReadPii());
    }

    @Transactional
    public AdminCustomerDetailResponse updateConsent(Long id, CustomerConsentRequest request) {
        User user = customer(id);
        CustomerConsent consent = store.findConsent(id, request.type()).orElseGet(() -> CustomerConsent.builder().user(user).type(request.type()).build());
        consent.setGranted(request.granted());
        consent.setSource(request.source().trim());
        consent.setPolicyVersion(blankToNull(request.policyVersion()));
        consent.setCapturedAt(Instant.now());
        store.saveConsent(consent);
        audit.record("customer.consent.update", "Customer", id.toString(), "type=" + request.type() + ";granted=" + request.granted());
        return detail(user, canReadPii());
    }

    private AdminCustomerDetailResponse detail(User user, boolean pii) {
        Long id = user.getUserId();
        CustomerProfile p = store.findProfile(id).orElse(null);
        var stats = store.stats(List.of(id)).get(id);
        var bookings = store.bookings(id).stream().sorted(Comparator.comparing(Booking::getBookingDate).reversed()).limit(50)
                .map(b -> new AdminCustomerDetailResponse.BookingActivity(b.getBookingId(), b.getBookingCode(), b.getStatus().name(), b.getSchedule().getScheduleId(), b.getSchedule().getDepartureTime(), value(b.getFinalAmount()), b.getBookingDate())).toList();
        var tickets = store.tickets(id).stream().limit(50).map(t -> new AdminCustomerDetailResponse.TicketActivity(t.getTicketId(), t.getTicketCode(), t.getStatus().name(), value(t.getPrice()), t.getIssuedAt())).toList();
        var payments = store.payments(id).stream().limit(50).map(x -> new AdminCustomerDetailResponse.PaymentActivity(x.getPaymentId(), x.getMethod().name(), x.getStatus().name(), value(x.getAmount()), x.getPaymentTime(), x.getTransactionId())).toList();
        return new AdminCustomerDetailResponse(summary(user, p, stats, pii), p == null || !pii ? null : p.getDateOfBirth(), p == null || !pii ? null : p.getGender(),
                p == null || !pii ? null : p.getAddress(), p == null ? null : p.getBlacklistReason(), p == null ? null : p.getBlacklistedUntil(),
                store.notes(id).stream().map(n -> new AdminCustomerDetailResponse.Note(n.getCustomerNoteId(), n.getContent(), n.getCreatedByUserId(), n.getCreatedAt())).toList(),
                store.tags(id).stream().map(a -> new AdminCustomerDetailResponse.Tag(a.getTag().getCustomerTagId(), a.getTag().getCode(), a.getTag().getName(), a.getTag().getColor())).toList(),
                store.consents(id).stream().map(c -> new AdminCustomerDetailResponse.Consent(c.getType().name(), c.isGranted(), c.getSource(), c.getPolicyVersion(), c.getCapturedAt())).toList(), bookings, tickets, payments);
    }

    private AdminCustomerSummaryResponse summary(User u, CustomerProfile p, AdminCustomerPort.CustomerStats s, boolean pii) {
        s = s == null ? new AdminCustomerPort.CustomerStats(0, 0, null) : s;
        return new AdminCustomerSummaryResponse(u.getUserId(), u.getFullName(), pii ? u.getEmail() : maskEmail(u.getEmail()), pii ? u.getPhone() : maskPhone(u.getPhone()),
                u.getStatus(), p != null && p.isBlacklisted(), s.bookingCount(), s.totalSpent(), s.lastBookingAt(), u.getVersion());
    }

    private User customer(Long id) { return store.findUser(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng")); }
    private CustomerProfile profile(User user) { return store.findProfile(user.getUserId()).orElseGet(() -> CustomerProfile.builder().user(user).build()); }
    private boolean canReadPii() { Authentication a = SecurityContextHolder.getContext().getAuthentication(); return a != null && a.getAuthorities().stream().anyMatch(x -> Set.of("customer.pii.read", "ROLE_ADMIN", "ROLE_SUPER_ADMIN").contains(x.getAuthority())); }
    private Long actorId() { Authentication a = SecurityContextHolder.getContext().getAuthentication(); return a == null ? null : store.findUserByEmail(a.getName()).map(User::getUserId).orElse(null); }
    private double value(Double v) { return v == null ? 0d : v; }
    private double value(BigDecimal v) { return v == null ? 0d : v.doubleValue(); }
    private String blankToNull(String v) { return v == null || v.isBlank() ? null : v.trim(); }
    private String safe(String v) { return v == null ? "" : v.replaceAll("[\\r\\n]", " "); }
    private String maskEmail(String v) { if (v == null || !v.contains("@")) return "***"; int at=v.indexOf('@'); return v.substring(0, Math.min(2, at)) + "***" + v.substring(at); }
    private String maskPhone(String v) { if (v == null || v.length() < 4) return "***"; return "***" + v.substring(v.length()-3); }
}
