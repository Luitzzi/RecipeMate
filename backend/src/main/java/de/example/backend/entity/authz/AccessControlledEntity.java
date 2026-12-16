package de.example.backend.entity.authz;

import java.io.Serializable;

import de.example.backend.entity.user.UserEntity;

/**
 * Entity whose access is checked per user.
 */
public interface AccessControlledEntity {
    Serializable getId();

    /**
     * Human-readable entity name used in logging, e.g. "Recipe".
     */
    String getEntityName();

    boolean isAccessibleBy(UserEntity user);

    boolean isEditableBy(UserEntity user);
}
