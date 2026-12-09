package de.example.backend.image;

import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.image.ImageEntity.ImageUploadStatus;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * An image follows the access rules of the recipe or folder it is attached to.
 */
class ImageEntityAccessTest {

    private UserEntity uploader;
    private UserEntity other;
    private ImageEntity image;

    @BeforeEach
    void setUp() {
        uploader = new UserEntity(UUID.randomUUID());
        other = new UserEntity(UUID.randomUUID());
        image = new ImageEntity(uploader, Instant.now(), "key", ImageUploadStatus.RESERVED);
    }

    @Test
    void unattachedImage_isOnlyAccessibleForUploader() {
        assertThat(image.isAccessibleBy(uploader)).isTrue();
        assertThat(image.isEditableBy(uploader)).isTrue();
        assertThat(image.isAccessibleBy(other)).isFalse();
        assertThat(image.isEditableBy(other)).isFalse();
    }

    @Test
    void imageOfOwnRecipe_followsRecipe() {
        recipeOf(uploader).setImages(List.of(image));

        assertThat(image.isAccessibleBy(uploader)).isTrue();
        assertThat(image.isEditableBy(uploader)).isTrue();
        assertThat(image.isAccessibleBy(other)).isFalse();
        assertThat(image.isEditableBy(other)).isFalse();
    }

    @Test
    void imageOfPublicRecipe_isViewableByAllButModifiableByNobody() {
        recipeOf(null).setImages(List.of(image));

        assertThat(image.isAccessibleBy(other)).isTrue();
        assertThat(image.isAccessibleBy(uploader)).isTrue();
        assertThat(image.isEditableBy(other)).isFalse();
        assertThat(image.isEditableBy(uploader)).isFalse();
    }

    @Test
    void imageOfFolder_followsFolder() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);

        assertThat(image.isAccessibleBy(uploader)).isTrue();
        assertThat(image.isEditableBy(uploader)).isTrue();
        assertThat(image.isAccessibleBy(other)).isFalse();
    }

    @Test
    void imageRemovedFromFolder_isDeletedAndInaccessibleForEveryone() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);

        folder.setImage(null);

        assertThat(image.getFolder()).isNull();
        assertThat(image.getStatus()).isEqualTo(ImageUploadStatus.DELETED);
        assertNoAccess(image);
    }

    @Test
    void imageReplacedInFolder_isDeleted() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);
        ImageEntity newImage = new ImageEntity(uploader, Instant.now(), "new", ImageUploadStatus.RESERVED);

        folder.setImage(newImage);

        assertThat(image.getStatus()).isEqualTo(ImageUploadStatus.DELETED);
        assertThat(newImage.isAccessibleBy(uploader)).isTrue();
    }

    @Test
    void sameImageSetAgain_isNotDeleted() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);

        folder.setImage(image);

        assertThat(image.getStatus()).isEqualTo(ImageUploadStatus.RESERVED);
        assertThat(image.isAccessibleBy(uploader)).isTrue();
    }

    @Test
    void imageRemovedFromRecipe_isDeletedAndInaccessibleForEveryone() {
        RecipeEntity recipe = recipeOf(uploader);
        recipe.setImages(List.of(image));

        recipe.removeImage("key");

        assertThat(recipe.getImages()).isEmpty();
        assertThat(image.getRecipe()).isNull();
        assertThat(image.getStatus()).isEqualTo(ImageUploadStatus.DELETED);
        assertNoAccess(image);
    }

    @Test
    void removeImage_rejectsUnknownKey() {
        RecipeEntity recipe = recipeOf(uploader);

        assertThatThrownBy(() -> recipe.removeImage("unknown"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void attachedImage_cannotBeAttachedTwice() {
        recipeOf(uploader).setImages(List.of(image));

        assertThatThrownBy(() -> recipeOf(uploader).setImages(List.of(image)))
                .isInstanceOf(IllegalStateException.class);
    }

    private void assertNoAccess(ImageEntity image) {
        for (UserEntity user : List.of(uploader, other)) {
            assertThat(image.isAccessibleBy(user)).isFalse();
            assertThat(image.isEditableBy(user)).isFalse();
        }
    }

    private RecipeEntity recipeOf(UserEntity owner) {
        RecipeEntity recipe = new RecipeEntity();
        recipe.setOwner(owner);
        return recipe;
    }
}
