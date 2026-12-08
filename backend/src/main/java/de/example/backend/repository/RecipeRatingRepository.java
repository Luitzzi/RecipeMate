package de.example.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import de.example.backend.entity.rating.RecipeRatingEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.fragments.PersistFragment;

public interface RecipeRatingRepository
        extends JpaRepository<RecipeRatingEntity, Long>, PersistFragment<RecipeRatingEntity> {

    List<RecipeRatingEntity> findAllByOwner(UserEntity user);

    List<RecipeRatingEntity> findAllByRecipeIdAndOwner(Long recipeId, UserEntity owner);
}
