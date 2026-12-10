package de.example.backend.entity.authz;

import de.example.backend.entity.user.UserEntity;

/**
 * Entity whose access is checked per user.
 */
public interface AccessControlledEntity {
    Long getId();

    /**
     * Human-readable entity name used in logging, e.g. "Recipe".
     */
    String getEntityName();

    boolean isAccessibleBy(UserEntity user);

    boolean isEditableBy(UserEntity user);
}
