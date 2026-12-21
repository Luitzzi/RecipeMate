package de.example.backend.service.exception.user;

import java.util.UUID;

/**
 * The Keycloak account could not be deleted. The data in our database is kept (rolled back),
 * so the user can try again.
 */
public class AccountDeletionFailedException extends RuntimeException {
    public AccountDeletionFailedException(UUID userId, Throwable cause) {
        super("The account " + userId + " could not be deleted in Keycloak.", cause);
    }
}
