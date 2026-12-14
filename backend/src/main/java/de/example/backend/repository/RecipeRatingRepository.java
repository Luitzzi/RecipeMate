package de.example.backend.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import de.example.backend.entity.rating.RecipeRatingEntity;
import de.example.backend.entity.rating.RecipeRatingEntity.RecipeRatingId;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.fragments.PersistFragment;

public interface RecipeRatingRepository
        extends JpaRepository<RecipeRatingEntity, RecipeRatingId>, PersistFragment<RecipeRatingEntity> {

    RecipeRatingEntity getById(RecipeRatingId id);

    List<RecipeRatingEntity> findAllByOwner(UserEntity user);

    List<RecipeRatingEntity> findAllByRecipeIdAndOwner(Long recipeId, UserEntity owner);

    Page<RecipeRatingEntity> findAllByRecipeIdOrderByDateDescIdOwnerIdAsc(Long recipeId, Pageable pageable);

}
