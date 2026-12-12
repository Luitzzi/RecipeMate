package de.example.backend.recipe;

import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.exception.NoAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Read access to recipes: own and public recipes are visible, foreign ones are not.
 */
public class RecipeAccessTest extends AbstractRecipeServiceTest {

    private UserEntity otherUser;
    private Long ownRecipeId;
    private Long foreignRecipeId;
    private Long publicRecipeId;

    @BeforeEach
    void setUpRecipes() {
        otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        ownRecipeId = recipeService.create(createRecipeUiDTO(), owner).getId();
        foreignRecipeId = recipeService.create(createRecipeUiDTO(), otherUser).getId();
        publicRecipeId = recipeService.createPublic(List.of(createRecipeUiDTO())).getFirst().getId();
        dataSchemaTestUtils.flushAndClear();
    }

    // ---------- get ----------

    @Test
    void get_returnsOwnRecipe() {
        assertThat(recipeService.get(ownRecipeId, owner)).map(RecipeUiDTO::getId).contains(ownRecipeId);
    }

    @Test
    void get_returnsPublicRecipe() {
        assertThat(recipeService.get(publicRecipeId, owner)).map(RecipeUiDTO::getId).contains(publicRecipeId);
    }

    @Test
    void get_rejectsRecipeOfOtherUser() {
        assertThatThrownBy(() -> recipeService.get(foreignRecipeId, owner))
                .isInstanceOf(NoAccessException.class);
    }

    // ---------- getAll ----------

    @Test
    void getAll_returnsOwnAndPublicRecipesButNoForeignOnes() {
        assertThat(recipeService.getAll(owner)).extracting(RecipeUiDTO::getId)
                .contains(ownRecipeId, publicRecipeId)
                .doesNotContain(foreignRecipeId);
    }

    // ---------- getForAi ----------

    @Test
    void getForAi_returnsOwnRecipe() {
        assertThat(recipeService.getForAi(ownRecipeId, owner)).isPresent();
    }

    @Test
    void getForAi_returnsPublicRecipe() {
        assertThat(recipeService.getForAi(publicRecipeId, owner)).isPresent();
    }

    @Test
    void getForAi_rejectsRecipeOfOtherUser() {
        assertThatThrownBy(() -> recipeService.getForAi(foreignRecipeId, owner))
                .isInstanceOf(NoAccessException.class);
    }
}
