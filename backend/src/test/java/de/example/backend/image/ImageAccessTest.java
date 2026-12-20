package de.example.backend.image;

import de.example.backend.boundary.dto.image_storage.ImageUrlUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.service.RecipeService;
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
    private RecipeService recipeService;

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
        ImageUrlUiDTO url = imageStorageService.getDownloadUrl(ownKey, owner);

        assertThat(url.getKey()).isEqualTo(ownKey);
        assertThat(url.getUrl()).isNotBlank();
    }

    @Test
    void createDownloadUrl_rejectsImageOfOtherUser() {
        assertThatThrownBy(() -> imageStorageService.getDownloadUrl(ownKey, otherUser))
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

        assertThat(imageStorageService.getDownloadUrl(ownKey, owner).getKey()).isEqualTo(ownKey);
        assertThatThrownBy(() -> imageStorageService.getDownloadUrl(ownKey, otherUser))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void createDownloadUrl_rejectsUnknownKey() {
        assertThatThrownBy(() -> imageStorageService.getDownloadUrl("users/unknown/key", owner))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getSortedDownloadUrls_returnsUrlsInRequestOrder() {
        String secondKey = imageStorageService.createUploadUrl("image/png", owner).getKey();
        String thirdKey = imageStorageService.createUploadUrl("image/png", owner).getKey();
        entityManager.flush();
        entityManager.clear();
        List<String> keys = List.of(thirdKey, ownKey, secondKey);

        List<ImageUrlUiDTO> urls = imageStorageService.getSortedDownloadUrls(keys, owner);

        assertThat(urls).extracting(ImageUrlUiDTO::getKey).containsExactlyElementsOf(keys);
        assertThat(urls).extracting(ImageUrlUiDTO::getUrl).allSatisfy(url -> assertThat(url).isNotBlank());
    }

    @Test
    void getSortedDownloadUrls_rejectsImageOfOtherUser() {
        assertThatThrownBy(() -> imageStorageService.getSortedDownloadUrls(List.of(ownKey), otherUser))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void getSortedDownloadUrls_returnsNothingForNoKeys() {
        assertThat(imageStorageService.getSortedDownloadUrls(List.of(), owner)).isEmpty();
    }

    private UserEntity persistUser() {
        UserEntity user = new UserEntity(UUID.randomUUID());
        entityManager.persist(user);
        return user;
    }
}
