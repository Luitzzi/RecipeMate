package de.example.backend.service;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.backend.boundary.dto.user.UserUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.UserRepository;
import de.example.backend.service.exception.user.UserNotFoundException;
import de.example.backend.service.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    /**
     * Same id as the "testuser" in keycloak/import/recipemate-realm.json
     */
    public static final UserEntity TEST_USER = new UserEntity(
            UUID.fromString("00000000-0000-0000-0000-000000000001"));

    /**
     * Same id as the "testuser2" in keycloak/import/recipemate-realm.json
     */
    public static final UserEntity TEST_USER_2 = new UserEntity(
            UUID.fromString("00000000-0000-0000-0000-000000000002"));

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional
    public void createTestUsersIfMissing() {
        for (UserEntity testUser : List.of(TEST_USER, TEST_USER_2)) {
            if (!userRepository.existsById(testUser.getId())) {
                userRepository.save(testUser);
                log.info("Created the test user {}", testUser.getId());
            } else {
                log.info("Skipping creating the test user {}. It already exists.", testUser.getId());
            }
        }
    }

    /**
     * Creates the user on its first request after the Keycloak registration.
     * The id is the "sub" claim of the token, so the DB user and the Keycloak account match.
     */
    @Transactional
    public void createUserIfMissing(UUID userId) {
        if (!userRepository.existsById(userId)) {
            userRepository.save(new UserEntity(userId));
            log.info("Created user {} on first login", userId);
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

    @Transactional
    public UserUiDTO getPreferences(UUID userId, Language language) {
        return userMapper.toUiDTO(load(userId), language);
    }

    /**
     * The user is managed by Hibernate inside the transaction,
     * so the changes are written to the DB on commit without an explicit save.
     */
    @Transactional
    public UserUiDTO updatePreferences(UUID userId, UserUiDTO userUiDTO, Language language) {
        UserEntity userEntity = load(userId);
        userMapper.updateEntity(userUiDTO, userEntity);
        return userMapper.toUiDTO(userEntity, language);
    }

    private UserEntity load(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
