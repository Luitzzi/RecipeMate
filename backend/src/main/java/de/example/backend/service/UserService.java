package de.example.backend.service;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.UserRepository;
import de.example.backend.repository.querydsl.UserQueries;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    /** Same id as the "testuser" in keycloak/import/recipemate-realm.json */
    public static final UserEntity TEST_USER = new UserEntity(
            UUID.fromString("00000000-0000-0000-0000-000000000001"),
            null, null, null);

    private final UserRepository userRepository;
    private final UserQueries userQueries;

    @Transactional
    public void createTestUserIfMissing() {
        if (!userRepository.existsById(TEST_USER.getId())) {
            userQueries.insert(TEST_USER);
            log.info("Created the test user {}", TEST_USER.getId());
        } else {
            log.info("Skipping creating the test user. It already exists.");
        }
    }

    /**
     * Id of the logged-in user: the "sub" claim of the validated Keycloak access token.
     * Never take the user id from the request body or path.
     */
    public UUID getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException("No authenticated user in the current request");
        }
        return UUID.fromString(token.getToken().getSubject());
    }

    /**
     * Reference to the logged-in user without loading it from the database.
     * Only valid for users that completed the onboarding (exist in the users table).
     */
    public UserEntity getCurrentUser() {
        return userRepository.getReferenceById(getCurrentUserId());
    }
}
