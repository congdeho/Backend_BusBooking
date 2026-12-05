package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.common.*;
import com.example.busbookingmanagement.application.dto.admin.AdminCustomerSummaryResponse;
import com.example.busbookingmanagement.application.port.out.*;
import com.example.busbookingmanagement.domain.model.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminCustomerServiceTest {
    @AfterEach void clearSecurity() { SecurityContextHolder.clearContext(); }

    @Test void masksPiiWhenActorDoesNotHavePiiPermission() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("auditor@example.com", "n/a", List.of(new SimpleGrantedAuthority("customer.read"))));
        User customer = User.builder().userId(7L).fullName("Nguyễn An").email("nguyen.an@example.com").phone("0901234567").status(User.Status.ACTIVE).build();
        AdminCustomerService service = new AdminCustomerService(new StubPort(customer, new AdminCustomerPort.CustomerStats(2, 500_000, LocalDateTime.now())), new NoopAudit());
        PageResult<AdminCustomerSummaryResponse> result = service.search("nguyen", null, new PageQuery(0, 20, "userId", false));
        assertEquals("ng***@example.com", result.content().get(0).email());
        assertEquals("***567", result.content().get(0).phone());
    }

    @Test void exposesPiiToExplicitlyAuthorizedActor() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("support@example.com", "n/a", List.of(new SimpleGrantedAuthority("customer.pii.read"))));
        User customer = User.builder().userId(8L).fullName("Trần Bình").email("binh@example.com").phone("0911222333").status(User.Status.ACTIVE).build();
        AdminCustomerService service = new AdminCustomerService(new StubPort(customer, new AdminCustomerPort.CustomerStats(0, 0, null)), new NoopAudit());
        var response = service.search(null, null, new PageQuery(0, 20, "userId", false)).content().get(0);
        assertEquals("binh@example.com", response.email());
        assertEquals("0911222333", response.phone());
    }

    private static final class StubPort implements AdminCustomerPort {
        private final User user; private final CustomerStats stats;
        private StubPort(User user, CustomerStats stats) { this.user=user; this.stats=stats; }
        public PageResult<User> search(String q,User.Status s,PageQuery p){return new PageResult<>(List.of(user),0,20,1,1);}
        public Optional<User> findUser(Long id){return Optional.of(user);} public Optional<User> findUserByEmail(String email){return Optional.empty();}
        public User saveUser(User value){return value;} public Map<Long,CustomerStats> stats(Collection<Long> ids){return Map.of(user.getUserId(),stats);}
        public Optional<CustomerProfile> findProfile(Long id){return Optional.empty();} public Map<Long,CustomerProfile> profiles(Collection<Long> ids){return Map.of();}
        public CustomerProfile saveProfile(CustomerProfile p){return p;} public List<CustomerNote> notes(Long id){return List.of();} public CustomerNote saveNote(CustomerNote n){return n;}
        public List<CustomerTagAssignment> tags(Long id){return List.of();} public CustomerTag saveTag(CustomerTag t){return t;} public Optional<CustomerTag> findTag(String c){return Optional.empty();}
        public boolean hasTag(Long u,Long t){return false;} public CustomerTagAssignment saveTagAssignment(CustomerTagAssignment a){return a;}
        public List<CustomerConsent> consents(Long id){return List.of();} public CustomerConsent saveConsent(CustomerConsent c){return c;} public Optional<CustomerConsent> findConsent(Long id,CustomerConsent.Type t){return Optional.empty();}
        public List<Booking> bookings(Long id){return List.of();} public List<Ticket> tickets(Long id){return List.of();} public List<Payment> payments(Long id){return List.of();}
    }

    private static final class NoopAudit implements AuditPort {
        public void record(String a,String r,String id,String d){}
        public PageResult<AuditLog> search(String a,String r,Long actor,PageQuery q){return new PageResult<>(List.of(),0,20,0,0);}
    }
}
