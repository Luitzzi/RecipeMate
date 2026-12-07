package de.example.backend.service;

import org.springframework.stereotype.Component;

import de.example.backend.entity.OwnedEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.exception.NoAccessException;

/**
 * Central access checks for entities.
 */
@Component
public class AccessGuard {

    public void assertOwner(OwnedEntity entity, UserEntity subject) {
        if (!entity.isOwnedBy(subject))
            throw new NoAccessException(entity.getEntityName() + " " + entity.getId(), subject.getId().toString());
    }
}
