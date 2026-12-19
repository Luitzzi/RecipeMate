package de.example.backend.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.fragments.PersistFragment;

public interface FolderRepository extends JpaRepository<FolderEntity, Long>, PersistFragment<FolderEntity> {

    List<FolderEntity> findAllByOwner(UserEntity user);

    boolean existsByNameAndOwner(String name, UserEntity owner);

    /**
     * Ordered by name ascending. The sort of the {@link Pageable} is not applied.
     */
    Page<FolderEntity> findAllByOwnerOrderByNameAsc(UserEntity owner, Pageable pageable);

    List<FolderEntity> findAllByRecipesIdAndOwner(Long recipeId, UserEntity owner);
}
