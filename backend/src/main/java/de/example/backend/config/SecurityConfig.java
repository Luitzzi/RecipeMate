package de.example.backend.config;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import de.example.backend.boundary.filter.UserProvisioningFilter;
import de.example.backend.service.UserService;

/**
 * Validates the Keycloak access token (JWT) on every API request.
 * Stateless: no session, no CSRF (the token is sent as Bearer header, not as cookie).
 * No CORS config needed: the frontend reaches the backend through the Vite proxy (same origin).
 */
@Configuration
public class SecurityConfig {

    /**
     * Realm role in Keycloak ("admin"), becomes the authority "ROLE_ADMIN".
     */
    public static final String ADMIN_ROLE = "ADMIN";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserService userService) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(ADMIN_ROLE)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(keycloakRealmRolesConverter())))
                // Registered Keycloak users get a row in the "users" table on their first request
                .addFilterAfter(new UserProvisioningFilter(userService), BearerTokenAuthenticationFilter.class)
                .build();
    }

    /**
     * Maps the Keycloak realm roles ("realm_access.roles" claim) to Spring authorities:
     * "admin" becomes "ROLE_ADMIN".
     */
    private static JwtAuthenticationConverter keycloakRealmRolesConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role.toString().toUpperCase(Locale.ROOT)))
                .toList();
    }
}
