package de.example.backend.repository;

import de.example.backend.entity.user.DeletedAccountEntity;
import de.example.backend.repository.fragments.PersistFragment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DeletedAccountRepository extends JpaRepository<DeletedAccountEntity, UUID>,
        PersistFragment<DeletedAccountEntity> {
}
