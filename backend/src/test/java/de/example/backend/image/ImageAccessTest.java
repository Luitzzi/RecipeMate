package de.example.backend.image;

import de.example.backend.boundary.dto.image_storage.ImageUrlUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.service.RecipeRatingService;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.exception.NoAccessException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.image_storage.ImageStorageService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Read access to images: only the uploader can request a download url.
 */
@SpringBootTest
@Transactional
public class ImageAccessTest {

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private RecipeRatingService recipeService;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    private UserEntity owner;
    private UserEntity otherUser;
    private String ownKey;

    @BeforeEach
    void setUp() {
        owner = persistUser();
        otherUser = persistUser();
        ownKey = imageStorageService.createUploadUrl("image/png", owner).getKey();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void createDownloadUrl_returnsUrlForOwnImage() {
        ImageUrlUiDTO url = imageStorageService.createDownloadUrl(ownKey, owner);

        assertThat(url.getKey()).isEqualTo(ownKey);
        assertThat(url.getUrl()).isNotBlank();
    }

    @Test
    void createDownloadUrl_rejectsImageOfOtherUser() {
        assertThatThrownBy(() -> imageStorageService.createDownloadUrl(ownKey, otherUser))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void createDownloadUrl_ofImageAttachedToRecipe_followsRecipeAccess() {
        when(s3Client.headObject(any(Consumer.class))).thenReturn(
                HeadObjectResponse.builder().contentType("image/png").contentLength(1L).build());
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of(ownKey));
        recipeService.create(recipe, owner);
        entityManager.flush();
        entityManager.clear();

        assertThat(imageStorageService.createDownloadUrl(ownKey, owner).getKey()).isEqualTo(ownKey);
        assertThatThrownBy(() -> imageStorageService.createDownloadUrl(ownKey, otherUser))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void createDownloadUrl_rejectsUnknownKey() {
        assertThatThrownBy(() -> imageStorageService.createDownloadUrl("users/unknown/key", owner))
                .isInstanceOf(NotFoundException.class);
    }

    private UserEntity persistUser() {
        UserEntity user = new UserEntity(UUID.randomUUID());
        entityManager.persist(user);
        return user;
    }
}
