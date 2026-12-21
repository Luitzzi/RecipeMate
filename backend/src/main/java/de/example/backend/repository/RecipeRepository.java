package de.example.backend.repository;

import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.fragments.PersistFragment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RecipeRepository extends JpaRepository<RecipeEntity, Long>, PersistFragment<RecipeEntity> {

    boolean existsByOwnerId(UUID ownerId);

    boolean existsByOwnerIsNull();

    Page<RecipeEntity> findAllByOwner(UserEntity user, Pageable pageable);

    List<RecipeEntity> findAllByOwner(UserEntity user);

    /**
     * Recipes of one user for the admin overview, newest first. The sort of the request is not applied.
     */
    Page<RecipeEntity> findAllByOwnerIdOrderByIdDesc(UUID ownerId, Pageable pageable);

    /**
     * Number of recipes per owner, for a page of users. Owners without recipes are missing in the result.
     */
    @Query("""
            select r.owner.id as ownerId, count(r) as recipeCount
            from RecipeEntity r
            where r.owner.id in :ownerIds
            group by r.owner.id
            """)
    List<RecipeCountByOwner> countByOwnerIds(@Param("ownerIds") Collection<UUID> ownerIds);

    interface RecipeCountByOwner {
        UUID getOwnerId();

        long getRecipeCount();
    }

}
