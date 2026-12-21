package de.example.backend.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.admin.AdminUserUiDTO;
import de.example.backend.boundary.dto.user.UserAccountUiDTO;
import de.example.backend.config.SecurityConfig;
import de.example.backend.boundary.dto.user.UserUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.recipe.Diet;
import de.example.backend.entity.user.DeletedAccountEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.DeletedAccountRepository;
import de.example.backend.repository.UserRepository;
import de.example.backend.service.exception.user.UserNotFoundException;
import de.example.backend.service.image_storage.ImageStorageService;
import de.example.backend.service.keycloak.KeycloakAdminClient;
import de.example.backend.service.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    /**
     * Same id as the "testuser" in docker/keycloak/import/recipemate-realm.json
     */
    public static final UserEntity TEST_USER = new UserEntity(
            UUID.fromString("00000000-0000-0000-0000-000000000001"), "testuser", "test@example.com");

    /**
     * Same id as the "testuser2" in docker/keycloak/import/recipemate-realm.json
     */
    public static final UserEntity TEST_USER_2 = new UserEntity(
            UUID.fromString("00000000-0000-0000-0000-000000000002"), "testuser2", "test2@example.com");

    private final UserRepository userRepository;
    private final DeletedAccountRepository deletedAccountRepository;
    private final UserMapper userMapper;
    private final FolderService folderService;
    private final RecipeService recipeService;
    private final IngredientService ingredientService;
    private final ImageStorageService imageStorageService;
    private final KeycloakAdminClient keycloakAdminClient;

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
     * Creates the logged-in user on its first request after the Keycloak registration
     * and keeps its username and email in sync with the token.
     * The id is the "sub" claim of the token, so the DB user and the Keycloak account match.
     */
    @Transactional
    public void syncCurrentUser() {
        Jwt token = getCurrentToken();
        UUID userId = UUID.fromString(token.getSubject());
        int changedRows = userRepository.upsertAccount(
                userId,
                Diet.OMNIVORE.name(),
                token.getClaimAsString(StandardClaimNames.PREFERRED_USERNAME),
                token.getClaimAsString(StandardClaimNames.EMAIL));
        if (changedRows > 0) {
            log.info("Created or updated user {} from its Keycloak token", userId);
        }
    }

    /**
     * Id of the logged-in user: the "sub" claim of the validated Keycloak access token.
     * Never take the user id from the request body or path.
     */
    public UUID getCurrentUserId() {
        return UUID.fromString(getCurrentToken().getSubject());
    }

    /**
     * Reference to the logged-in user without loading it from the database.
     * Only valid for users that completed the onboarding (exist in the users table).
     */
    public UserEntity getCurrentUser() {
        return userRepository.getReferenceById(getCurrentUserId());
    }

    /**
     * Username and email of the logged-in user, as synced from Keycloak.
     */
    @Transactional(readOnly = true)
    public UserAccountUiDTO getCurrentAccount() {
        return userMapper.toAccountUiDTO(load(getCurrentUserId()), isCurrentUserAdmin());
    }

    /**
     * Whether the token of the logged-in user contains the Keycloak realm role "admin".
     */
    public boolean isCurrentUserAdmin() {
        String adminAuthority = "ROLE_" + SecurityConfig.ADMIN_ROLE;
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> adminAuthority.equals(authority.getAuthority()));
    }

    /**
     * The user finished or skipped the preferences wizard, it is not shown again.
     */
    @Transactional
    public UserAccountUiDTO completeOnboarding(UUID userId) {
        UserEntity user = load(userId);
        user.completeOnboarding(Instant.now());
        return userMapper.toAccountUiDTO(user, isCurrentUserAdmin());
    }

    /**
     * Deletes the user with all its data and at the end the Keycloak account.
     * If Keycloak fails, the transaction is rolled back and nothing is deleted.
     */
    @Transactional
    public void deleteAccount(UUID userId) {
        UserEntity user = load(userId);
        folderService.deleteAllOwnedBy(user);
        recipeService.deleteAllOwnedBy(user);
        ingredientService.deleteAllCustomOf(user);
        imageStorageService.deleteAllOf(user);
        userRepository.delete(user);
        // otherwise the still valid token would create the user again
        deletedAccountRepository.persist(new DeletedAccountEntity(userId, Instant.now()));
        // flush before Keycloak, so DB errors happen first
        userRepository.flush();
        keycloakAdminClient.deleteUser(userId);
        log.info("Deleted user {} with all its data", userId);
    }

    /**
     * All users with their number of recipes, for the admin overview.
     * Only reachable for admins (see SecurityConfig).
     */
    @Transactional(readOnly = true)
    public PageUiDTO<AdminUserUiDTO> getPageForAdmin(Pageable pageable) {
        // Unsorted on purpose: the order is fixed in the repository method
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        Page<UserEntity> users = userRepository.findAllByOrderByUsernameAscIdAsc(unsorted);
        Map<UUID, Long> recipeCounts = recipeService.countByOwners(
                users.getContent().stream().map(UserEntity::getId).toList());
        return PageUiDTO.from(users.map(user ->
                userMapper.toAdminUiDTO(user, recipeCounts.getOrDefault(user.getId(), 0L))));
    }

    /**
     * One user for the admin overview of its recipes.
     * Only reachable for admins (see SecurityConfig).
     */
    @Transactional(readOnly = true)
    public AdminUserUiDTO getForAdmin(UUID userId) {
        UserEntity user = load(userId);
        long recipeCount = recipeService.countByOwners(List.of(userId)).getOrDefault(userId, 0L);
        return userMapper.toAdminUiDTO(user, recipeCount);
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

    private Jwt getCurrentToken() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException("No authenticated user in the current request");
        }
        return token.getToken();
    }

    private UserEntity load(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
