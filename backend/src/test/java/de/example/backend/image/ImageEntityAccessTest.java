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
        assertThat(image.canView(uploader)).isTrue();
        assertThat(image.canModify(uploader)).isTrue();
        assertThat(image.canView(other)).isFalse();
        assertThat(image.canModify(other)).isFalse();
    }

    @Test
    void imageOfOwnRecipe_followsRecipe() {
        recipeOf(uploader).setImages(List.of(image));

        assertThat(image.canView(uploader)).isTrue();
        assertThat(image.canModify(uploader)).isTrue();
        assertThat(image.canView(other)).isFalse();
        assertThat(image.canModify(other)).isFalse();
    }

    @Test
    void imageOfPublicRecipe_isViewableByAllButModifiableByNobody() {
        recipeOf(null).setImages(List.of(image));

        assertThat(image.canView(other)).isTrue();
        assertThat(image.canView(uploader)).isTrue();
        assertThat(image.canModify(other)).isFalse();
        assertThat(image.canModify(uploader)).isFalse();
    }

    @Test
    void imageOfFolder_followsFolder() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);

        assertThat(image.canView(uploader)).isTrue();
        assertThat(image.canModify(uploader)).isTrue();
        assertThat(image.canView(other)).isFalse();
    }

    @Test
    void imageReplacedInFolder_isDetachedAgain() {
        FolderEntity folder = new FolderEntity();
        folder.setOwner(uploader);
        folder.setImage(image);

        folder.setImage(null);

        assertThat(image.getFolder()).isNull();
        assertThat(image.canView(other)).isFalse();
    }

    @Test
    void attachedImage_cannotBeAttachedTwice() {
        recipeOf(uploader).setImages(List.of(image));

        assertThatThrownBy(() -> recipeOf(uploader).setImages(List.of(image)))
                .isInstanceOf(IllegalStateException.class);
    }

    private RecipeEntity recipeOf(UserEntity owner) {
        RecipeEntity recipe = new RecipeEntity();
        recipe.setOwner(owner);
        return recipe;
    }
}
