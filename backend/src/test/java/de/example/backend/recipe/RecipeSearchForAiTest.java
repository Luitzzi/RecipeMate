package de.example.backend.recipe;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeSummaryAiDTO;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static de.example.backend.recipe.RecipeTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * search-recipes tool backing method: same filter/access rules as {@link de.example.backend.service.RecipeService#filter},
 * mapped to the lean AI summary DTO.
 */
public class RecipeSearchForAiTest extends AbstractRecipeServiceTest {

    private UserEntity otherUser;

    @BeforeEach
    void setUpOtherUser() {
        otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        dataSchemaTestUtils.flushAndClear();
    }

    @Test
    void searchForAi_returnsOwnAndPublicRecipes_excludesForeign() {
        Long ownId = recipeService.create(createRecipeUiDTO(), owner).getId();
        Long foreignId = recipeService.create(createRecipeUiDTO(), otherUser).getId();
        Long publicId = recipeService.createPublic(List.of(createRecipeUiDTO())).getFirst().getId();
        dataSchemaTestUtils.flushAndClear();

        PageUiDTO<RecipeSummaryAiDTO> page = recipeService.searchForAi(new RecipeFilterUiDTO(), owner, 0);

        assertThat(page.getContent())
                .extracting(RecipeSummaryAiDTO::getId)
                .contains(ownId, publicId)
                .doesNotContain(foreignId);
    }

    @Test
    void searchForAi_appliesCookTimeFilter() {
        RecipeUiDTO quick = createRecipeUiDTO();
        quick.setTitle("Quick");
        quick.setCookTimeInMinutes(10);
        Long quickId = recipeService.create(quick, owner).getId();

        RecipeUiDTO slow = createRecipeUiDTO();
        slow.setTitle("Slow");
        slow.setCookTimeInMinutes(90);
        recipeService.create(slow, owner);
        dataSchemaTestUtils.flushAndClear();

        RecipeFilterUiDTO filter = new RecipeFilterUiDTO();
        filter.setMaxCookTimeInMinutes(30);

        PageUiDTO<RecipeSummaryAiDTO> page = recipeService.searchForAi(filter, owner, 0);

        assertThat(page.getContent())
                .extracting(RecipeSummaryAiDTO::getId)
                .containsExactly(quickId);
    }

    @Test
    void searchForAi_matchesPartOfTitleIgnoringCase() {
        RecipeUiDTO carbonara = createRecipeUiDTO();
        carbonara.setTitle("Zitronen Carbonara Spezial");
        Long carbonaraId = recipeService.create(carbonara, owner).getId();

        RecipeUiDTO other = createRecipeUiDTO();
        other.setTitle("Zitronen Risotto Spezial");
        Long otherId = recipeService.create(other, owner).getId();
        dataSchemaTestUtils.flushAndClear();

        RecipeFilterUiDTO filter = new RecipeFilterUiDTO();
        filter.setTitle(" carbonara ");

        PageUiDTO<RecipeSummaryAiDTO> page = recipeService.searchForAi(filter, owner, 0);

        assertThat(page.getContent())
                .extracting(RecipeSummaryAiDTO::getId)
                .contains(carbonaraId)
                .doesNotContain(otherId);
    }

    @Test
    void searchForAi_paginates() {
        // maxCookTimeInMinutes excludes the database's seeded public recipes (cookTimeInMinutes=55),
        // so the count here is not affected by standing data.
        for (int i = 0; i < 12; i++) {
            RecipeUiDTO recipe = createRecipeUiDTO();
            recipe.setTitle("Recipe " + i);
            recipe.setCookTimeInMinutes(5);
            recipeService.create(recipe, owner);
        }
        dataSchemaTestUtils.flushAndClear();

        RecipeFilterUiDTO filter = new RecipeFilterUiDTO();
        filter.setMaxCookTimeInMinutes(10);

        PageUiDTO<RecipeSummaryAiDTO> firstPage = recipeService.searchForAi(filter, owner, 0);
        PageUiDTO<RecipeSummaryAiDTO> secondPage = recipeService.searchForAi(filter, owner, 1);

        assertThat(firstPage.getContent()).hasSize(10);
        assertThat(secondPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(12);
    }

    @Test
    void searchForAi_mapsSummaryFields() {
        RecipeUiDTO created = recipeService.create(createRecipeUiDTO(), owner);
        dataSchemaTestUtils.flushAndClear();

        RecipeSummaryAiDTO summary = recipeService.searchForAi(new RecipeFilterUiDTO(), owner, 0)
                .getContent().getFirst();

        assertThat(summary.getId()).isEqualTo(created.getId());
        assertThat(summary.getTitle()).isEqualTo(TITLE);
        assertThat(summary.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(summary.getCookTimeInMinutes()).isEqualTo(COOK_TIME_IN_MINUTES);
        assertThat(summary.getDifficulty()).isEqualTo(DIFFICULTY);
        assertThat(summary.getDiet()).isEqualTo(DIET);
    }
}
