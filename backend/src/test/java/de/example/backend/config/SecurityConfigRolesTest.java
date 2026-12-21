package de.example.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keycloak realm roles become Spring authorities, "admin" is required for /api/admin/**.
 */
class SecurityConfigRolesTest {

    @Test
    void realmRoles_becomeRoleAuthorities() {
        Jwt jwt = token(Map.of("realm_access", Map.of("roles", List.of("admin", "offline_access"))));

        assertThat(SecurityConfig.realmRoles(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_OFFLINE_ACCESS");
    }

    @Test
    void tokenWithoutRealmRoles_hasNoAuthorities() {
        assertThat(SecurityConfig.realmRoles(token(Map.of()))).isEmpty();
    }

    private static Jwt token(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "none").subject("user");
        claims.forEach(builder::claim);
        return builder.build();
    }
}
