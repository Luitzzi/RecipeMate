package de.example.backend.repository;

import de.example.backend.entity.user.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    boolean existsById(UUID id);

    /**
     * All users for the admin overview, sorted by username.
     */
    Page<UserEntity> findAllByOrderByUsernameAscIdAsc(Pageable pageable);

    List<UserEntity> findAllByNewsletterEnabledTrueAndEmailIsNotNull();

    /**
     * Creates the user or updates its username and email in one atomic statement.
     * Parallel requests of a new user therefore cannot insert the same id twice.
     * A deleted account is never created again, even if its token is still valid.
     * Unchanged rows are not written. Native query, because JPQL and QueryDSL offer no upsert.
     *
     * @return number of inserted or updated rows (0 = already up to date)
     */
    @Modifying
    @Query(value = """
            INSERT INTO users (id, diet, newsletter_enabled, username, email)
            SELECT :id, :diet, false, :username, :email
            WHERE NOT EXISTS (SELECT 1 FROM deleted_accounts WHERE id = :id)
            ON CONFLICT (id) DO UPDATE
                SET username = EXCLUDED.username, email = EXCLUDED.email
                WHERE users.username IS DISTINCT FROM EXCLUDED.username
                   OR users.email IS DISTINCT FROM EXCLUDED.email
            """, nativeQuery = true)
    int upsertAccount(
            @Param("id") UUID id,
            @Param("diet") String diet,
            @Param("username") String username,
            @Param("email") String email);
}
