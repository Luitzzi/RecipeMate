package de.example.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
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

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserService userService) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                // Registered Keycloak users get a row in the "users" table on their first request
                .addFilterAfter(new UserProvisioningFilter(userService), BearerTokenAuthenticationFilter.class)
                .build();
    }
}
