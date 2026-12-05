package de.example.backend.entity;

import de.example.backend.entity.user.UserEntity;
import jakarta.annotation.Nullable;

/**
 * Entity that belongs to one user, or to nobody if it is public.
 * The owner can view and modify it. Public entities can be viewed by all and modified by nobody.
 */
public interface OwnedEntity extends AccessControlledEntity {

    /**
     * Null if the entity is public (e.g. seeded data).
     */
    @Nullable
    UserEntity getOwner();

    default boolean isPublic() {
        return getOwner() == null;
    }

    @Override
    default boolean canView(UserEntity user) {
        return isPublic() || isOwner(user);
    }

    @Override
    default boolean canModify(UserEntity user) {
        return isOwner(user);
    }

    private boolean isOwner(UserEntity user) {
        UserEntity owner = getOwner();
        return owner != null && owner.getId().equals(user.getId());
    }
}
