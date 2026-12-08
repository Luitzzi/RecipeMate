package de.example.backend.recipe;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.Unit;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.query.IngredientQueries;
import de.example.backend.service.exception.NoAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static de.example.backend.recipe.RecipeTestData.standingIngredient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Access to ingredients: standing data and own custom ingredients are visible, custom ingredients of other users are
 * not.
 */
public class IngredientAccessTest extends AbstractRecipeServiceTest {

    @Autowired
    private IngredientQueries ingredientQueries;

    private UserEntity otherUser;
    private IngredientEntity ownCustom;
    private IngredientEntity foreignCustom;

    @BeforeEach
    void setUpIngredients() {
        otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        ownCustom = customIngredientOf("Own saffron", owner);
        foreignCustom = customIngredientOf("Foreign truffle", otherUser);
        ingredientService.createAll(List.of(ownCustom, foreignCustom));
        dataSchemaTestUtils.flushAndClear();
    }

    // ---------- create recipe with ingredient ID ----------

    @Test
    void create_acceptsStandingDataIngredient() {
        assertThat(createRecipeWith(spaghetti).getId()).isNotNull();
    }

    @Test
    void create_acceptsOwnCustomIngredient() {
        assertThat(createRecipeWith(ownCustom).getId()).isNotNull();
    }

    @Test
    void create_rejectsCustomIngredientOfOtherUser() {
        assertThatThrownBy(() -> createRecipeWith(foreignCustom))
                .isInstanceOf(NoAccessException.class);
    }

    // ---------- list ----------

    @Test
    void getAllWithCustomCreated_containsStandingDataAndOwnButNotForeign() {
        Set<Long> ids = ingredientService.getAllWithCustomCreated(owner, Language.EN).stream()
                .map(IngredientUiDTO::getId)
                .collect(Collectors.toSet());

        assertThat(ids)
                .contains(spaghetti.getId(), ketchup.getId(), ownCustom.getId())
                .doesNotContain(foreignCustom.getId());
    }

    /**
     * Consistency of {@code OwnedEntity#isAccessibleBy} and {@code OwnedEntity#viewableBy} for ingredients.
     */
    @Test
    void query_findsExactlyTheIngredientsTheEntityRuleAllows() {
        UserEntity userWithoutIngredients = new UserEntity(UUID.randomUUID());
        entityManager.persist(userWithoutIngredients);
        List<Long> createdIds = List.of(spaghetti.getId(), ownCustom.getId(), foreignCustom.getId());
        dataSchemaTestUtils.flushAndClear();

        for (UserEntity subject : List.of(owner, otherUser, userWithoutIngredients)) {
            Set<Long> allowedByEntity = createdIds.stream()
                    .map(id -> ingredientRepository.findById(id).orElseThrow())
                    .filter(ingredient -> ingredient.isAccessibleBy(subject))
                    .map(IngredientEntity::getId)
                    .collect(Collectors.toSet());

            Set<Long> foundByQuery = ingredientQueries.findAllViewableBy(subject).stream()
                    .map(IngredientEntity::getId)
                    .filter(createdIds::contains)
                    .collect(Collectors.toSet());

            assertThat(foundByQuery)
                    .as("ingredients visible to user %s", subject.getId())
                    .isEqualTo(allowedByEntity);
        }
    }

    private RecipeUiDTO createRecipeWith(IngredientEntity ingredient) {
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.getIngredients().add(standingIngredient(ingredient, new BigDecimal("1"), Unit.GRAM));
        return recipeService.create(recipe, owner);
    }

    private static IngredientEntity customIngredientOf(String name, UserEntity user) {
        IngredientEntity ingredient = new IngredientEntity();
        ingredient.setCustomName(name);
        ingredient.setCreatedBy(user);
        return ingredient;
    }
}
