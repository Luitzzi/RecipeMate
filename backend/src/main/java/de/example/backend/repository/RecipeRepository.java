package de.example.backend.repository;

import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.repository.fragments.PersistFragment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RecipeRepository extends JpaRepository<RecipeEntity, Long>, PersistFragment<RecipeEntity> {

    boolean existsByOwnerId(UUID ownerId);

    boolean existsByOwnerIsNull();

}
