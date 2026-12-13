package de.example.backend.recipe;

import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.query.RecipeQueries;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Consistency of the two forms of the visibility rule: {@code OwnedEntity#isAccessibleBy} (one loaded entity)
 * and {@code OwnedEntity#viewableBy} (query). For every user both must see the same recipes.
 */
public class OwnedEntityVisibilityTest extends AbstractRecipeServiceTest {

    @Autowired
    private RecipeQueries recipeQueries;

    @Test
    void query_findsExactlyTheRecipesTheEntityRuleAllows() {
        UserEntity otherUser = new UserEntity(UUID.randomUUID());
        UserEntity userWithoutRecipes = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        entityManager.persist(userWithoutRecipes);
        List<Long> createdIds = List.of(
                recipeService.create(createRecipeUiDTO(), owner).getId(),
                recipeService.create(createRecipeUiDTO(), otherUser).getId(),
                recipeService.createPublic(List.of(createRecipeUiDTO())).getFirst().getId());
        dataSchemaTestUtils.flushAndClear();

        for (UserEntity subject : List.of(owner, otherUser, userWithoutRecipes)) {
            Set<Long> allowedByEntity = createdIds.stream()
                    .map(id -> recipeRepository.findById(id).orElseThrow())
                    .filter(recipe -> recipe.isAccessibleBy(subject))
                    .map(RecipeEntity::getId)
                    .collect(Collectors.toSet());

            Set<Long> foundByQuery = recipeQueries
                    .findPageViewableMatchingFilter(new RecipeFilterUiDTO(), subject, PageRequest.of(0, 10_000))
                    .stream()
                    .map(RecipeEntity::getId)
                    .filter(createdIds::contains)
                    .collect(Collectors.toSet());

            assertThat(foundByQuery)
                    .as("recipes visible to user %s", subject.getId())
                    .isEqualTo(allowedByEntity);
        }
    }
}
