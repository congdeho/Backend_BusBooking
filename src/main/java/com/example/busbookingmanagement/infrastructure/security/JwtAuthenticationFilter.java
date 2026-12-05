package com.example.busbookingmanagement.infrastructure.security;

import com.example.busbookingmanagement.infrastructure.config.TraceIdFilter;
import com.example.busbookingmanagement.infrastructure.security.JwtUtil;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRoleRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.RolePermissionRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.StaffProfileRepository;
import com.example.busbookingmanagement.domain.model.UserRole;
import com.example.busbookingmanagement.domain.model.StaffProfile;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest req, @NonNull HttpServletResponse res, @NonNull FilterChain chain)
            throws ServletException, IOException {
        String path = req.getServletPath();

        // Only skip JWT processing for the public auth endpoints (login/register/google)
        if (path.startsWith("/api/auth/login") ||
                path.startsWith("/api/auth/register") ||
                path.startsWith("/api/auth/google") ||
                path.startsWith("/swagger-ui") ||
                path.startsWith("/api-docs") ||
                path.startsWith("/v3/api-docs") ||
                path.startsWith("/ws")) {
            chain.doFilter(req, res);
            return;
        }

        try {
            String header = req.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7);
                logger.debug("Authorization header present for path [{}], attempting JWT processing (token length={})", path, token.length());
                Long userId = null;
                String email = null;

                try {
                    userId = jwtUtil.extractUserId(token);
                    email = jwtUtil.extractEmail(token);
                } catch (Exception ex) {
                    logger.warn("Failed to extract claims from token: {}", ex.getMessage());
                    unauthorized(req, res);
                    return;
                }

                if ((userId != null || email != null) && SecurityContextHolder.getContext().getAuthentication() == null) {
                    User user = null;
                    if (email != null) {
                        user = userRepository.findByEmail(email).orElse(null);
                    }
                    if (user == null && userId != null) {
                        user = userRepository.findById(userId).orElse(null);
                    }

                    if (user != null && user.getStatus() == User.Status.ACTIVE && isStaffActive(user.getUserId())) {
                        // validate token before trusting it
                        boolean valid = false;
                        try {
                            valid = jwtUtil.validateToken(token);
                        } catch (Exception ex) {
                            logger.warn("Token validation failed: {}", ex.getMessage());
                        }

                        if (valid) {
                            List<UserRole> userRoles = userRoleRepository.findWithRoleByUserId(user.getUserId());
                            List<Long> roleIds = new ArrayList<>();
                            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                            for (UserRole userRole : userRoles) {
                                String roleName = userRole.getRole().getRoleName();
                                roleIds.add(userRole.getRole().getRoleId());
                                authorities.add(new SimpleGrantedAuthority(roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName));
                            }
                            if (authorities.isEmpty() && user.getRole() != null) {
                                String legacyRole = user.getRole().getRoleName();
                                roleIds.add(user.getRole().getRoleId());
                                authorities.add(new SimpleGrantedAuthority(legacyRole.startsWith("ROLE_") ? legacyRole : "ROLE_" + legacyRole));
                            }
                            if (!roleIds.isEmpty()) {
                                rolePermissionRepository.findPermissionCodesByRoleIds(roleIds).stream()
                                        .map(SimpleGrantedAuthority::new)
                                        .forEach(authorities::add);
                            }

                            logger.debug("Setting authentication for user [{}] with {} authorities", user.getEmail(), authorities.size());

                            UserDetails userDetails = org.springframework.security.core.userdetails.User
                                    .withUsername(user.getEmail())
                                    .password(user.getPassword())
                                    .authorities(authorities)
                                    .build();

                            UsernamePasswordAuthenticationToken authToken =
                                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                            SecurityContextHolder.getContext().setAuthentication(authToken);
                            logger.debug("JWT authentication set for user: {}", user.getEmail());
                        } else {
                            // inside this branch `user` is known non-null (checked above), so log directly
                            logger.debug("JWT token invalid for user candidate: {}", user.getEmail());
                            unauthorized(req, res);
                            return;
                        }
                    } else {
                        logger.debug("No user found matching token claims (email/userId)");
                        unauthorized(req, res);
                        return;
                    }
                }
            } else {
                logger.debug("No Bearer Authorization header present for path [{}]", path);
            }
        } catch (Exception ex) {
            logger.error("Unexpected error in JwtAuthenticationFilter: {}", ex.getMessage(), ex);
            unauthorized(req, res);
            return;
        }

        // continue filter chain
        chain.doFilter(req, res);
    }

    private void unauthorized(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
        detail.setTitle("Unauthorized");
        detail.setInstance(URI.create(request.getRequestURI()));
        detail.setProperty("code", "INVALID_ACCESS_TOKEN");
        detail.setProperty("traceId", response.getHeader(TraceIdFilter.HEADER));
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), detail);
    }

    private boolean isStaffActive(Long userId) {
        return staffProfileRepository.findByUserUserId(userId)
                .map(profile -> profile.getStatus() == StaffProfile.Status.ACTIVE)
                .orElse(true);
    }
}
