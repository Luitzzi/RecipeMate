package de.example.backend.entity.image;

import de.example.backend.entity.authz.AccessControlledEntity;
import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = ImageEntity.tableName)
@Getter
@Setter
@NoArgsConstructor
/**
 * An image follows the access rules of the recipe or folder it is attached to.
 * Until it is attached (status RESERVED) only the uploader can access it.
 */
public class ImageEntity implements AccessControlledEntity {
    public static final String tableName = "images";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false, unique = true)
    private String key;

    /**
     * The recipe the image is attached to. At most one of recipe and folder is set.
     * Set by {@link RecipeEntity}, never directly.
     */
    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    private RecipeEntity recipe;

    /**
     * The folder the image is attached to. Set by {@link FolderEntity}, never
     * directly.
     */
    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private FolderEntity folder;

    public enum ImageUploadStatus {
        /**
         * Uploaded, not attached yet. Removed by the garbage collector after 24 hours.
         */
        RESERVED,
        ACTIVE,
        /**
         * Detached from its recipe or folder. Nobody can access it, the garbage
         * collector removes it.
         */
        DELETED
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImageUploadStatus status;

    public ImageEntity(UserEntity createdBy, Instant createdAt, String key, ImageUploadStatus status) {
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.key = key;
        this.status = status;
    }

    public void attachTo(RecipeEntity recipe) {
        assertNotAttached();
        this.recipe = recipe;
    }

    public void attachTo(FolderEntity folder) {
        assertNotAttached();
        this.folder = folder;
    }

    /**
     * Detaches the image. It is deleted, because it cannot be reattached.
     */
    public void detachFromFolder() {
        this.folder = null;
        this.status = ImageUploadStatus.DELETED;
    }

    /**
     * Detaches the image. It is deleted, because it cannot be reattached.
     */
    public void detachFromRecipe() {
        this.recipe = null;
        this.status = ImageUploadStatus.DELETED;
    }

    private void assertNotAttached() {
        if (recipe != null || folder != null)
            throw new IllegalStateException("Image " + key + " is already attached.");
    }

    @Override
    public boolean canView(UserEntity user) {
        if (isDeleted())
            return false;
        if (recipe != null)
            return recipe.canView(user);
        if (folder != null)
            return folder.canView(user);
        return isUploader(user);
    }

    @Override
    public boolean canModify(UserEntity user) {
        if (isDeleted())
            return false;
        if (recipe != null)
            return recipe.canModify(user);
        if (folder != null)
            return folder.canModify(user);
        return isUploader(user);
    }

    private boolean isDeleted() {
        return status == ImageUploadStatus.DELETED;
    }

    private boolean isUploader(UserEntity user) {
        return createdBy.getId().equals(user.getId());
    }

    @Override
    public String getEntityName() {
        return "Image";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true; // Ensures x.equals(x) == true
        if (!(o instanceof ImageEntity that))
            return false;
        return getId() != null && Objects.equals(getId(), that.getId()); // Id is null if the entity was not persisted
                                                                         // yet. If so comparing it by id is not
                                                                         // possible.
    }

    @Override
    public int hashCode() {
        // Id is only assigned on persist -> Constant hashcode
        return ImageEntity.class.hashCode();
    }
}
