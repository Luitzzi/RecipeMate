package de.example.backend.entity;

import de.example.backend.entity.user.UserEntity;

/**
 * Entity that belongs to exactly one user.
 */
public interface OwnedEntity {
    Long getId();

    UserEntity getOwner();

    /**
     * Human-readable entity name used in logging, e.g. "Recipe".
     */
    String getEntityName();

    default boolean isOwnedBy(UserEntity user) {
        return getOwner().getId().equals(user.getId());
    }
}
