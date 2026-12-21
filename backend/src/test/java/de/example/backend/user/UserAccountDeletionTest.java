package de.example.backend.user;

import de.example.backend.boundary.dto.folder.FolderUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.image.ImageEntity.ImageUploadStatus;
import de.example.backend.entity.recipe.Unit;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.recipe.DataSchemaTestUtils;
import de.example.backend.repository.FolderRepository;
import de.example.backend.repository.ImageRepository;
import de.example.backend.repository.IngredientRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.repository.UserRepository;
import de.example.backend.service.FolderService;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import de.example.backend.service.exception.user.AccountDeletionFailedException;
import de.example.backend.service.exception.user.UserNotFoundException;
import de.example.backend.service.keycloak.KeycloakAdminClient;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static de.example.backend.recipe.RecipeTestData.customIngredient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Deleting an account removes all data of the user and its Keycloak account, and nothing of other users.
 */
@SpringBootTest
@Transactional
class UserAccountDeletionTest {

    @Autowired
    private UserService userService;
    @Autowired
    private FolderService folderService;
    @Autowired
    private RecipeService recipeService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private FolderRepository folderRepository;
    @Autowired
    private RecipeRepository recipeRepository;
    @Autowired
    private IngredientRepository ingredientRepository;
    @Autowired
    private ImageRepository imageRepository;
    @Autowired
    private DataSchemaTestUtils dataSchemaTestUtils;
    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;
    @MockitoBean
    private KeycloakAdminClient keycloakAdminClient;

    private UserEntity owner;
    private UserEntity otherUser;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        owner = new UserEntity(UUID.randomUUID());
        otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(owner);
        entityManager.persist(otherUser);
        // Every uploaded image is a valid png
        when(s3Client.headObject(any(Consumer.class))).thenReturn(HeadObjectResponse.builder()
                .contentType("image/png")
                .contentLength(1_000L)
                .build());
        dataSchemaTestUtils.flushAndClear();
    }

    @Test
    void deleteAccount_removesAllDataOfTheUser() {
        Long recipeId = createRecipeWithImageAndCustomIngredient(owner, "own");
        Long folderId = createFolderWithImageAndRecipe(owner, "own", recipeId);
        dataSchemaTestUtils.flushAndClear();

        userService.deleteAccount(owner.getId());
        dataSchemaTestUtils.flushAndClear();

        assertThat(userRepository.findById(owner.getId())).isEmpty();
        assertThat(recipeRepository.findById(recipeId)).isEmpty();
        assertThat(folderRepository.findById(folderId)).isEmpty();
        assertThat(ingredientRepository.findAllByCreatedBy(entityManager.getReference(UserEntity.class, owner.getId())))
                .isEmpty();
        assertThat(imageRepository.findByKey("own-recipe-image")).isEmpty();
        assertThat(imageRepository.findByKey("own-folder-image")).isEmpty();
        verify(keycloakAdminClient).deleteUser(owner.getId());
    }

    @Test
    void deleteAccount_keepsDataOfOtherUsers() {
        Long foreignRecipeId = createRecipeWithImageAndCustomIngredient(otherUser, "foreign");
        Long foreignFolderId = createFolderWithImageAndRecipe(otherUser, "foreign", foreignRecipeId);
        createRecipeWithImageAndCustomIngredient(owner, "own");
        dataSchemaTestUtils.flushAndClear();

        userService.deleteAccount(owner.getId());
        dataSchemaTestUtils.flushAndClear();

        assertThat(userRepository.findById(otherUser.getId())).isPresent();
        assertThat(recipeRepository.findById(foreignRecipeId)).isPresent();
        assertThat(folderRepository.findById(foreignFolderId)).isPresent();
        assertThat(ingredientRepository.findAllByCreatedBy(otherUser)).hasSize(1);
        assertThat(imageRepository.findByKey("foreign-recipe-image")).isPresent();
        assertThat(imageRepository.findByKey("foreign-folder-image")).isPresent();
    }

    @Test
    void deleteAccount_withoutAnyData_deletesUser() {
        userService.deleteAccount(owner.getId());
        dataSchemaTestUtils.flushAndClear();

        assertThat(userRepository.findById(owner.getId())).isEmpty();
        verify(keycloakAdminClient).deleteUser(owner.getId());
    }

    @Test
    void deleteAccount_stillValidTokenDoesNotCreateTheUserAgain() {
        userService.deleteAccount(owner.getId());
        dataSchemaTestUtils.flushAndClear();

        int changedRows = userRepository.upsertAccount(owner.getId(), "OMNIVORE", "name", "mail@example.com");

        assertThat(changedRows).isZero();
        assertThat(userRepository.findById(owner.getId())).isEmpty();
    }

    @Test
    void deleteAccount_keycloakFails_throws() {
        doThrow(new AccountDeletionFailedException(owner.getId(), new RuntimeException("down")))
                .when(keycloakAdminClient).deleteUser(owner.getId());

        assertThatThrownBy(() -> userService.deleteAccount(owner.getId()))
                .isInstanceOf(AccountDeletionFailedException.class);
    }

    @Test
    void deleteAccount_unknownUser_throwsAndDoesNotCallKeycloak() {
        UUID unknown = UUID.randomUUID();

        assertThatThrownBy(() -> userService.deleteAccount(unknown))
                .isInstanceOf(UserNotFoundException.class);
        verify(keycloakAdminClient, never()).deleteUser(unknown);
    }

    private Long createRecipeWithImageAndCustomIngredient(UserEntity user, String prefix) {
        String imageKey = prefix + "-recipe-image";
        reserveImage(imageKey, user);
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of(imageKey));
        recipe.setIngredients(List.of(customIngredient(prefix + " saffron", BigDecimal.ONE, Unit.GRAM)));
        return recipeService.create(recipe, user).getId();
    }

    private Long createFolderWithImageAndRecipe(UserEntity user, String prefix, Long recipeId) {
        String imageKey = prefix + "-folder-image";
        reserveImage(imageKey, user);
        FolderUiDTO folder = new FolderUiDTO();
        folder.setName(prefix + " folder");
        folder.setImageKey(imageKey);
        Long folderId = folderService.create(folder, user).getId();
        folderService.addRecipe(folderId, recipeId, user);
        return folderId;
    }

    private void reserveImage(String key, UserEntity createdBy) {
        entityManager.persist(new ImageEntity(
                entityManager.getReference(UserEntity.class, createdBy.getId()),
                Instant.now(), key, ImageUploadStatus.RESERVED));
    }
}
