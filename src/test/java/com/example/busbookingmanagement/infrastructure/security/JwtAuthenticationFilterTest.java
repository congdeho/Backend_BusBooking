package com.example.busbookingmanagement.infrastructure.security;

import com.example.busbookingmanagement.infrastructure.persistence.repository.RolePermissionRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.StaffProfileRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRoleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        JwtUtil jwtUtil = new JwtUtil("current-test-secret-at-least-32-bytes-long", 60_000);
        filter = new JwtAuthenticationFilter(
                jwtUtil,
                unused(UserRepository.class),
                unused(UserRoleRepository.class),
                unused(RolePermissionRepository.class),
                unused(StaffProfileRepository.class),
                new ObjectMapper(),
                unused(com.example.busbookingmanagement.infrastructure.persistence.repository.StaffDepotScopeRepository.class)
        );
    }

    @Test
    void invalidBearerTokenReturnsUnauthorizedInsteadOfFallingThroughAsForbidden() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/v1/fleet/buses");
        String staleToken = new JwtUtil("different-test-secret-at-least-32-bytes", 60_000)
                .generateToken(1L, "Demo Admin", "admin@example.com", "ADMIN");
        request.addHeader("Authorization", "Bearer " + staleToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean();
        FilterChain chain = (req, res) -> chainCalled.set(true);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertEquals("application/problem+json", response.getContentType());
        assertTrue(response.getContentAsString().contains("INVALID_ACCESS_TOKEN"));
        assertFalse(chainCalled.get());
    }

    @Test
    void missingBearerTokenContinuesForPublicAuthorizationRules() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/routes");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean();
        FilterChain chain = (req, res) -> chainCalled.set(true);

        filter.doFilter(request, response, chain);

        assertTrue(chainCalled.get());
    }

    @SuppressWarnings("unchecked")
    private static <T> T unused(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> { throw new AssertionError(type.getSimpleName() + " must not be called"); });
    }
}
