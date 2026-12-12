package com.example.busbookingmanagement.infrastructure.persistence.adapter;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.port.out.AdminCustomerPort;
import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import com.example.busbookingmanagement.domain.model.*;
import com.example.busbookingmanagement.infrastructure.persistence.repository.*;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class AdminCustomerAdapter implements AdminCustomerPort {
    private final UserRepository users;
    private final UserRoleRepository roles;
    private final StaffProfileRepository staff;
    private final CustomerProfileRepository profiles;
    private final CustomerNoteRepository noteRepository;
    private final CustomerTagRepository tagRepository;
    private final CustomerTagAssignmentRepository assignmentRepository;
    private final CustomerConsentRepository consentRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public PageResult<User> search(String query, User.Status status, PageQuery pq) {
        String sort = Set.of("fullName", "email", "status", "userId").contains(pq.sortBy()) ? pq.sortBy() : "userId";
        Page<User> page = users.findAll((root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Subquery<Long> customerRole = cq.subquery(Long.class);
            var ur = customerRole.from(UserRole.class);
            customerRole.select(ur.get("user").get("userId"))
                    .where(cb.equal(ur.get("role").get("roleName"), "CUSTOMER"));
            predicates.add(cb.or(cb.equal(root.get("role").get("roleName"), "CUSTOMER"), root.get("userId").in(customerRole)));
            if (query != null && !query.isBlank()) {
                String value = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("fullName")), value), cb.like(cb.lower(root.get("email")), value), cb.like(cb.lower(root.get("phone")), value)));
            }
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(Predicate[]::new));
        }, PageRequest.of(pq.page(), pq.size(), Sort.by(pq.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC, sort)));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override public Optional<User> findUser(Long id) {
        if (staff.findByUserUserId(id).isPresent()) return Optional.empty();
        return users.findById(id).filter(user -> {
            var assigned = roles.findWithRoleByUserId(id);
            return assigned.isEmpty()
                    ? user.getRole() != null && "CUSTOMER".equals(user.getRole().getRoleName())
                    : assigned.stream().allMatch(role -> "CUSTOMER".equals(role.getRole().getRoleName()));
        });
    }
    @Override public Optional<User> findUserByEmail(String email) { return users.findByEmail(email); }
    @Override public User saveUser(User user) { return users.save(user); }

    @Override
    public Map<Long, CustomerStats> stats(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Long, Long> counts = new HashMap<>();
        Map<Long, LocalDateTime> latest = new HashMap<>();
        var depotIds = AdminDepotAccess.depotIds();
        var bookingStats = depotIds.isEmpty() ? bookingRepository.summarizeByUserIds(ids)
                : bookingRepository.summarizeByUserAndDepotIds(ids, depotIds);
        bookingStats.forEach(row -> {
            counts.put((Long) row[0], (Long) row[1]);
            latest.put((Long) row[0], (LocalDateTime) row[2]);
        });
        Map<Long, Double> spent = new HashMap<>();
        var paymentStats = depotIds.isEmpty() ? paymentRepository.summarizeSuccessfulByUserIds(ids)
                : paymentRepository.summarizeSuccessfulByUserAndDepotIds(ids, depotIds);
        paymentStats.forEach(row -> spent.put((Long) row[0], ((Number) row[1]).doubleValue()));
        Map<Long, CustomerStats> result = new HashMap<>();
        ids.forEach(id -> result.put(id, new CustomerStats(counts.getOrDefault(id, 0L), spent.getOrDefault(id, 0d), latest.get(id))));
        return result;
    }

    @Override public Optional<CustomerProfile> findProfile(Long id) { return profiles.findByUserUserId(id); }
    @Override public Map<Long, CustomerProfile> profiles(Collection<Long> ids) {
        Map<Long, CustomerProfile> result = new HashMap<>();
        profiles.findByUserUserIdIn(ids).forEach(p -> result.put(p.getUser().getUserId(), p));
        return result;
    }
    @Override public CustomerProfile saveProfile(CustomerProfile p) { return profiles.save(p); }
    @Override public List<CustomerNote> notes(Long id) { return noteRepository.findByUserUserIdOrderByCreatedAtDesc(id); }
    @Override public CustomerNote saveNote(CustomerNote n) { return noteRepository.save(n); }
    @Override public List<CustomerTagAssignment> tags(Long id) { return assignmentRepository.findByUserUserIdOrderByAssignedAtAsc(id); }
    @Override public CustomerTag saveTag(CustomerTag t) { return tagRepository.save(t); }
    @Override public Optional<CustomerTag> findTag(String code) { return tagRepository.findByCodeIgnoreCase(code); }
    @Override public boolean hasTag(Long userId, Long tagId) { return assignmentRepository.existsByUserUserIdAndTagCustomerTagId(userId, tagId); }
    @Override public CustomerTagAssignment saveTagAssignment(CustomerTagAssignment a) { return assignmentRepository.save(a); }
    @Override public List<CustomerConsent> consents(Long id) { return consentRepository.findByUserUserIdOrderByCapturedAtDesc(id); }
    @Override public CustomerConsent saveConsent(CustomerConsent c) { return consentRepository.save(c); }
    @Override public Optional<CustomerConsent> findConsent(Long id, CustomerConsent.Type type) { return consentRepository.findByUserUserIdAndType(id, type); }
    @Override public List<Booking> bookings(Long id) { return bookingRepository.findByUserUserId(id).stream().filter(b -> AdminDepotAccess.allows(b.getSchedule().getDepot())).toList(); }
    @Override public List<Ticket> tickets(Long id) { return ticketRepository.findByBookingUserUserIdOrderByIssuedAtDesc(id).stream().filter(t -> AdminDepotAccess.allows(t.getBooking().getSchedule().getDepot())).toList(); }
    @Override public List<Payment> payments(Long id) { return paymentRepository.findByBookingUserUserIdOrderByPaymentTimeDesc(id).stream().filter(p -> AdminDepotAccess.allows(p.getBooking().getSchedule().getDepot())).toList(); }
}
