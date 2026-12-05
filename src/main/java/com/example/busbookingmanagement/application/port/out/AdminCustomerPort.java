package com.example.busbookingmanagement.application.port.out;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.domain.model.*;
import java.time.LocalDateTime;
import java.util.*;

public interface AdminCustomerPort {
    record CustomerStats(long bookingCount, double totalSpent, LocalDateTime lastBookingAt) {}
    PageResult<User> search(String query, User.Status status, PageQuery pageQuery);
    Optional<User> findUser(Long userId);
    Optional<User> findUserByEmail(String email);
    User saveUser(User user);
    Map<Long, CustomerStats> stats(Collection<Long> userIds);
    Optional<CustomerProfile> findProfile(Long userId);
    Map<Long, CustomerProfile> profiles(Collection<Long> userIds);
    CustomerProfile saveProfile(CustomerProfile profile);
    List<CustomerNote> notes(Long userId);
    CustomerNote saveNote(CustomerNote note);
    List<CustomerTagAssignment> tags(Long userId);
    CustomerTag saveTag(CustomerTag tag);
    Optional<CustomerTag> findTag(String code);
    boolean hasTag(Long userId, Long tagId);
    CustomerTagAssignment saveTagAssignment(CustomerTagAssignment assignment);
    List<CustomerConsent> consents(Long userId);
    CustomerConsent saveConsent(CustomerConsent consent);
    Optional<CustomerConsent> findConsent(Long userId, CustomerConsent.Type type);
    List<Booking> bookings(Long userId);
    List<Ticket> tickets(Long userId);
    List<Payment> payments(Long userId);
}
