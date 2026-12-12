package de.example.backend.recipe;

import de.example.backend.boundary.dto.mealprep.MealPlanDayUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.MealPlanService;
import de.example.backend.service.exception.InvalidMealPlanException;
import de.example.backend.service.exception.NoAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static de.example.backend.recipe.RecipeTestData.createRecipeUiDTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Own and public recipes can be planned, foreign ones cannot.
 */
public class MealPlanRecipeAccessTest extends AbstractRecipeServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 10, 26);

    @Autowired
    private MealPlanService mealPlanService;

    private Long ownRecipeId;
    private Long foreignRecipeId;
    private Long publicRecipeId;

    @BeforeEach
    void setUpRecipes() {
        UserEntity otherUser = new UserEntity(UUID.randomUUID());
        entityManager.persist(otherUser);
        ownRecipeId = recipeService.create(createRecipeUiDTO(), owner).getId();
        foreignRecipeId = recipeService.create(createRecipeUiDTO(), otherUser).getId();
        publicRecipeId = recipeService.createPublic(List.of(createRecipeUiDTO())).getFirst().getId();
        dataSchemaTestUtils.flushAndClear();
    }

    @Test
    void save_acceptsOwnAndPublicRecipes() {
        mealPlanService.save(day(publicRecipeId, ownRecipeId), owner);
        dataSchemaTestUtils.flushAndClear();

        assertThat(mealPlanService.getRange(owner, DATE, DATE))
                .singleElement()
                .satisfies(day -> assertThat(day.getRecipeIds()).containsExactly(publicRecipeId, ownRecipeId));
    }

    @Test
    void save_rejectsRecipeOfOtherUser() {
        assertThatThrownBy(() -> mealPlanService.save(day(foreignRecipeId), owner))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void save_rejectsUnknownRecipe() {
        assertThatThrownBy(() -> mealPlanService.save(day(-1L), owner))
                .isInstanceOf(InvalidMealPlanException.class);
    }

    private MealPlanDayUiDTO day(Long... recipeIds) {
        MealPlanDayUiDTO day = new MealPlanDayUiDTO();
        day.setDate(DATE);
        day.setRecipeIds(List.of(recipeIds));
        return day;
    }
}
