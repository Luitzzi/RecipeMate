package de.example.backend.repository;

import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.fragments.PersistFragment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngredientRepository extends JpaRepository<IngredientEntity, Long>,
        PersistFragment<IngredientEntity> {

    List<IngredientEntity> findAllByCreatedBy(UserEntity createdBy);

    Optional<IngredientEntity> findByIdAndCreatedByNull(Long id);

    List<IngredientEntity> findAllByCreatedByNull();

}
