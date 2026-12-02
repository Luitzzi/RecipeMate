package de.example.backend.boundary.filter;

import de.example.backend.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates the user in the "users" table on its first request after the Keycloak registration.
 * Keycloak owns the account (name, email, password), the backend only stores the id (= token "sub").
 * Registered in {@link de.example.backend.config.SecurityConfig} after the token validation,
 * not as @Component, otherwise it would run twice.
 */
@RequiredArgsConstructor
public class UserProvisioningFilter extends OncePerRequestFilter {

    private final UserService userService;

    /** Ids already checked since startup, avoids a DB lookup on every request. */
    private final Set<UUID> knownUserIds = ConcurrentHashMap.newKeySet();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken) {
            UUID userId = userService.getCurrentUserId();
            if (!knownUserIds.contains(userId)) {
                createUserIfMissing(userId);
                knownUserIds.add(userId);
            }
        }
        filterChain.doFilter(request, response);
    }

    private void createUserIfMissing(UUID userId) {
        try {
            userService.createUserIfMissing(userId);
        } catch (DataIntegrityViolationException e) {
            // Parallel first requests of the same user: another request inserted it already
        }
    }
}
