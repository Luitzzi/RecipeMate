package de.example.backend.service;

import org.springframework.stereotype.Component;

import de.example.backend.entity.authz.AccessControlledEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.exception.NoAccessException;

/**
 * Central access checks for entities.
 */
@Component
public class AccessGuard {

    public void assertCanView(AccessControlledEntity entity, UserEntity subject) {
        if (!entity.isAccessibleBy(subject))
            throw noAccess(entity, subject);
    }

    public void assertCanModify(AccessControlledEntity entity, UserEntity subject) {
        if (!entity.isEditableBy(subject))
            throw noAccess(entity, subject);
    }

    private NoAccessException noAccess(AccessControlledEntity entity, UserEntity subject) {
        return new NoAccessException(entity.getEntityName() + " " + entity.getId(), subject.getId().toString());
    }
}
