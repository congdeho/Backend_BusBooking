package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.domain.model.Depot;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

/** Depot assignments are loaded from the database for each authenticated request. */
public final class AdminDepotAccess {
    public static final String CONSOLE = "admin.console";
    public static final String DEPOT_PREFIX = "scope.depot.";

    private AdminDepotAccess() { }

    public static Set<Long> depotIds() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || isGlobalAdmin(auth)) return Set.of();
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(code -> code.startsWith(DEPOT_PREFIX))
                .map(code -> Long.valueOf(code.substring(DEPOT_PREFIX.length())))
                .collect(Collectors.toUnmodifiableSet());
    }

    public static boolean allows(Depot depot) {
        Set<Long> ids = depotIds();
        return ids.isEmpty() || (depot != null && ids.contains(depot.getDepotId()));
    }

    public static void require(Depot depot) {
        if (!allows(depot)) throw new AccessDeniedException("Tài nguyên nằm ngoài phạm vi bãi được phân công");
    }

    public static void requireGlobal() {
        if (!depotIds().isEmpty()) throw new AccessDeniedException("Thao tác này cần phạm vi toàn hệ thống");
    }

    private static boolean isGlobalAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(x -> Set.of("ROLE_ADMIN", "ROLE_SUPER_ADMIN").contains(x.getAuthority()));
    }
}
