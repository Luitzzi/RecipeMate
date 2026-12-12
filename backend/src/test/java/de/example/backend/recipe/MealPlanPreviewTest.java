package de.example.backend.recipe;

import de.example.backend.boundary.dto.mealprep.MealPlanDayPreviewUiDTO;
import de.example.backend.boundary.dto.mealprep.MealPlanDayUiDTO;
import de.example.backend.boundary.dto.mealprep.MealPlanRecipeUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.MealPlanService;
import de.example.backend.service.exception.InvalidMealPlanException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

public class MealPlanPreviewTest extends AbstractRecipeServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 10, 26);

    @Autowired
    private MealPlanService mealPlanService;

    @Test
    void getPreview_containsEveryDayInOrderIncludingUnplannedDays() {
        Long curry = createRecipe("Curry", owner);
        plan(MONDAY.plusDays(1), owner, curry);
        dataSchemaTestUtils.flushAndClear();

        List<MealPlanDayPreviewUiDTO> preview = mealPlanService.getPreview(owner, MONDAY, 3);

        assertThat(preview).extracting(MealPlanDayPreviewUiDTO::getDate)
                .containsExactly(MONDAY, MONDAY.plusDays(1), MONDAY.plusDays(2));
        assertThat(preview.get(0).getRecipes()).isEmpty();
        assertThat(preview.get(1).getRecipes()).extracting(MealPlanRecipeUiDTO::getTitle)
                .containsExactly("Curry");
        assertThat(preview.get(2).getRecipes()).isEmpty();
    }

    @Test
    void getPreview_keepsRecipeOrderAndDuplicatesOfADay() {
        Long lasagne = createRecipe("Lasagne", owner);
        Long curry = createRecipe("Curry", owner);
        plan(MONDAY, owner, curry, lasagne, curry);
        dataSchemaTestUtils.flushAndClear();

        List<MealPlanDayPreviewUiDTO> preview = mealPlanService.getPreview(owner, MONDAY, 1);

        assertThat(preview.getFirst().getRecipes())
                .extracting(MealPlanRecipeUiDTO::getId, MealPlanRecipeUiDTO::getTitle)
                .containsExactly(
                        tuple(curry, "Curry"),
                        tuple(lasagne, "Lasagne"),
                        tuple(curry, "Curry"));
    }

    @Test
    void getPreview_excludesDaysOutsideTheRangeAndOfOtherUsers() {
        UserEntity otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        plan(MONDAY, otherUser, createRecipe("Foreign", otherUser));
        plan(MONDAY.plusDays(5), owner, createRecipe("Later", owner));
        dataSchemaTestUtils.flushAndClear();

        List<MealPlanDayPreviewUiDTO> preview = mealPlanService.getPreview(owner, MONDAY, 5);

        assertThat(preview).hasSize(5)
                .allSatisfy(day -> assertThat(day.getRecipes()).isEmpty());
    }

    @Test
    void getPreview_withDaysOutOfBounds_throws() {
        assertThatThrownBy(() -> mealPlanService.getPreview(owner, MONDAY, 0))
                .isInstanceOf(InvalidMealPlanException.class);
        assertThatThrownBy(() -> mealPlanService.getPreview(owner, MONDAY, MealPlanService.MAX_PREVIEW_DAYS + 1))
                .isInstanceOf(InvalidMealPlanException.class);
    }

    private Long createRecipe(String title, UserEntity recipeOwner) {
        RecipeUiDTO recipe = createRecipeUiDTO();
        recipe.setTitle(title);
        return recipeService.create(recipe, recipeOwner).getId();
    }

    private void plan(LocalDate date, UserEntity dayOwner, Long... recipeIds) {
        MealPlanDayUiDTO day = new MealPlanDayUiDTO();
        day.setDate(date);
        day.setRecipeIds(List.of(recipeIds));
        mealPlanService.save(day, dayOwner);
    }
}
