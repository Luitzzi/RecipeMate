package de.example.backend.entity.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Id of a deleted account. Its token is still valid for a few minutes,
 * so this stops the provisioning filter from creating the user again.
 */
@Entity
@Table(name = DeletedAccountEntity.tableName)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeletedAccountEntity {
    public static final String tableName = "deleted_accounts";

    /**
     * The id of the deleted user ("sub" claim of its Keycloak token).
     */
    @Id
    private UUID id;

    @Column(nullable = false)
    private Instant deletedAt;

    public DeletedAccountEntity(UUID id, Instant deletedAt) {
        this.id = id;
        this.deletedAt = deletedAt;
    }
}
