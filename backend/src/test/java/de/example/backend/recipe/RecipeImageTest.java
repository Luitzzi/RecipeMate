package de.example.backend.recipe;

import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.image.ImageEntity.ImageUploadStatus;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.exception.image.InvalidImageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.time.Instant;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static de.example.backend.recipe.RecipeTestData.createRecipeAiDTO;
import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RecipeImageTest extends AbstractRecipeServiceTest {

    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;

    // Objects that exist in the mocked S3 bucket, by key
    private final Map<String, HeadObjectResponse> uploadedObjects = new HashMap<>();

    @BeforeEach
    void setUp() {
        mockS3HeadObject();
    }

    @Test
    void create_activatesUploadedImages() {
        uploadImage("image-a");
        uploadImage("image-b");
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("image-a", "image-b"));

        RecipeUiDTO created = recipeService.create(recipe, owner);
        dataSchemaTestUtils.flushAndClear();

        assertThat(created.getImageKeys()).containsExactly("image-a", "image-b");
        RecipeEntity loaded = loadRecipe(created);
        assertThat(loaded.getImages())
                .extracting(ImageEntity::getKey, ImageEntity::getStatus)
                .containsExactly(
                        tuple("image-a", ImageUploadStatus.ACTIVE),
                        tuple("image-b", ImageUploadStatus.ACTIVE));
    }

    @Test
    void create_keepsImageOrder() {
        // Persisted in a different order than requested to ensure the request order wins
        uploadImage("image-c");
        uploadImage("image-a");
        uploadImage("image-b");
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("image-a", "image-b", "image-c"));

        RecipeUiDTO created = recipeService.create(recipe, owner);
        dataSchemaTestUtils.flushAndClear();

        RecipeEntity loaded = loadRecipe(created);
        assertThat(loaded.getImages())
                .extracting(ImageEntity::getKey)
                .containsExactly("image-a", "image-b", "image-c");
        assertThat(loaded.getCoverImage())
                .map(ImageEntity::getKey)
                .contains("image-a");
    }

    @Test
    void create_rejectsDuplicateImageKeys() {
        uploadImage("image-a");
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("image-a", "image-a"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void create_rejectsUnknownImageKey() {
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("unknown"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class);
        verify(s3Client, never()).headObject(any(Consumer.class));
    }

    @Test
    void create_rejectsImageOfOtherUser() {
        UserEntity otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        uploadImage("foreign-image", otherUser, ImageUploadStatus.RESERVED, "image/png", 1_000L);
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("foreign-image"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class);
        verify(s3Client, never()).headObject(any(Consumer.class));
    }

    @Test
    void create_rejectsAlreadyActiveImage() {
        uploadImage("active-image", owner, ImageUploadStatus.ACTIVE, "image/png", 1_000L);
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("active-image"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void create_rejectsImageNotUploadedToR2() {
        reserveImage("reserved-only");
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("reserved-only"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("not uploaded");
    }

    @Test
    void create_rejectsImageWithInvalidContentType() {
        uploadImage("pdf-image", owner, ImageUploadStatus.RESERVED, "application/pdf", 1_000L);
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("pdf-image"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("application/pdf");
    }

    @Test
    void create_rejectsImageExceedingMaxSize() {
        uploadImage("huge-image", owner, ImageUploadStatus.RESERVED, "image/png", MAX_IMAGE_SIZE_BYTES + 1);
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("huge-image"));

        assertThatThrownBy(() -> recipeService.create(recipe, owner))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("maximum size");
    }

    @Test
    void create_acceptsImageWithMaxSize() {
        uploadImage("max-image", owner, ImageUploadStatus.RESERVED, "image/png", MAX_IMAGE_SIZE_BYTES);
        dataSchemaTestUtils.flushAndClear();
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setImageKeys(List.of("max-image"));

        RecipeUiDTO created = recipeService.create(recipe, owner);

        assertThat(created.getImageKeys()).containsExactly("max-image");
    }

    @Test
    void createFromAi_activatesImages() {
        uploadImage("image-a");
        uploadImage("image-b");
        dataSchemaTestUtils.flushAndClear();
        RecipeAiDTO recipe = createRecipeAiDTO();
        recipe.setImageKeys(List.of("image-b", "image-a"));

        Long id = recipeService.createFromAi(recipe, owner);
        dataSchemaTestUtils.flushAndClear();

        RecipeEntity loaded = recipeRepository.findById(id).orElseThrow();
        assertThat(loaded.getImages())
                .extracting(ImageEntity::getKey, ImageEntity::getStatus)
                .containsExactly(
                        tuple("image-b", ImageUploadStatus.ACTIVE),
                        tuple("image-a", ImageUploadStatus.ACTIVE));
    }

    @Test
    void createFromAi_rejectsImageOfOtherUser() {
        UserEntity otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        uploadImage("foreign-image", otherUser, ImageUploadStatus.RESERVED, "image/png", 1_000L);
        dataSchemaTestUtils.flushAndClear();
        RecipeAiDTO recipe = createRecipeAiDTO();
        recipe.setImageKeys(List.of("foreign-image"));

        assertThatThrownBy(() -> recipeService.createFromAi(recipe, owner))
                .isInstanceOf(InvalidImageException.class);
    }

    /**
     * Answers HeadObject requests from {@link #uploadedObjects}
     * and throws a 404 like S3 for every other key.
     */
    @SuppressWarnings("unchecked")
    private void mockS3HeadObject() {
        when(s3Client.headObject(any(Consumer.class))).thenAnswer(invocation -> {
            Consumer<HeadObjectRequest.Builder> buildRequest = invocation.getArgument(0);
            HeadObjectRequest.Builder requestBuilder = HeadObjectRequest.builder();
            buildRequest.accept(requestBuilder);
            String key = requestBuilder.build().key();

            HeadObjectResponse response = uploadedObjects.get(key);
            if (response == null)
                throw NoSuchKeyException.builder().statusCode(404).message("Not found").build();
            return response;
        });
    }

    /**
     * Reserves an image in the db without uploading it to S3.
     */
    private void reserveImage(String key) {
        entityManager.persist(new ImageEntity(owner, Instant.now(), key, ImageUploadStatus.RESERVED));
    }

    /**
     * Reserves a valid image for the owner and uploads it to the mocked S3.
     */
    private void uploadImage(String key) {
        uploadImage(key, owner, ImageUploadStatus.RESERVED, "image/png", 1_000L);
    }

    private void uploadImage(
            String key, UserEntity createdBy, ImageUploadStatus status,
            String contentType, long contentLength) {
        entityManager.persist(new ImageEntity(createdBy, Instant.now(), key, status));
        uploadedObjects.put(key, HeadObjectResponse.builder()
                .contentType(contentType)
                .contentLength(contentLength)
                .build());
    }
}
