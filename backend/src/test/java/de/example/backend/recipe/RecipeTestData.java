package de.example.backend.recipe;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.recipe.OvenStepDTO;
import de.example.backend.boundary.dto.recipe.PrepareStepDTO;
import de.example.backend.boundary.dto.recipe.StoveStepDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeIngredientUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.Diet;
import de.example.backend.entity.recipe.OvenStepEntity.OvenMode;
import de.example.backend.entity.recipe.StoveStepEntity.HeatLevel;
import de.example.backend.entity.recipe.Unit;

import java.math.BigDecimal;

/**
 * Stateless builders for recipe DTOs used in tests.
 */
public final class RecipeTestData {

    public static final String TITLE = "Title";
    public static final String DESCRIPTION = "Description";
    public static final int COOK_TIME_IN_MINUTES = 30;
    public static final int DIFFICULTY = 2;
    public static final Diet DIET = Diet.OMNIVORE;
    public static final String NOTE = "Note";
    public static final Language LANGUAGE = Language.EN;

    private RecipeTestData() {
    }

    public static RecipeUiDTO createRecipeUiDTO() {
        RecipeUiDTO recipe = new RecipeUiDTO();
        recipe.setTitle(TITLE);
        recipe.setDescription(DESCRIPTION);
        recipe.setCookTimeInMinutes(COOK_TIME_IN_MINUTES);
        recipe.setDifficulty(DIFFICULTY);
        recipe.setDiet(DIET);
        recipe.setNote(NOTE);
        recipe.setLanguage(LANGUAGE);
        return recipe;
    }

    public static RecipeAiDTO createRecipeAiDTO() {
        RecipeAiDTO recipe = new RecipeAiDTO();
        recipe.setTitle(TITLE);
        recipe.setDescription(DESCRIPTION);
        recipe.setCookTimeInMinutes(COOK_TIME_IN_MINUTES);
        recipe.setDifficulty(DIFFICULTY);
        recipe.setDiet(DIET);
        recipe.setNote(NOTE);
        recipe.setLanguage(LANGUAGE);
        return recipe;
    }

    public static RecipeIngredientUiDTO standingIngredient(IngredientEntity ingredient, BigDecimal amount, Unit unit) {
        IngredientUiDTO ingredientUiDTO = new IngredientUiDTO();
        ingredientUiDTO.setId(ingredient.getId());
        ingredientUiDTO.setName(ingredient.getName(Language.EN));
        return recipeIngredient(ingredientUiDTO, amount, unit);
    }

    public static RecipeIngredientUiDTO customIngredient(String name, BigDecimal amount, Unit unit) {
        IngredientUiDTO ingredientUiDTO = new IngredientUiDTO();
        ingredientUiDTO.setName(name);
        return recipeIngredient(ingredientUiDTO, amount, unit);
    }

    public static PrepareStepDTO prepareStep(String description) {
        PrepareStepDTO step = new PrepareStepDTO();
        step.setDescription(description);
        return step;
    }

    public static OvenStepDTO ovenStep(
            String description, int temperatureC, OvenMode ovenMode,
            int durationSeconds, boolean preheat) {
        OvenStepDTO step = new OvenStepDTO();
        step.setDescription(description);
        step.setTemperatureC(temperatureC);
        step.setOvenMode(ovenMode);
        step.setDurationSeconds(durationSeconds);
        step.setPreheat(preheat);
        return step;
    }

    public static StoveStepDTO stoveStep(String description, HeatLevel heatLevel) {
        StoveStepDTO step = new StoveStepDTO();
        step.setDescription(description);
        step.setHeatLevel(heatLevel);
        return step;
    }

    private static RecipeIngredientUiDTO recipeIngredient(IngredientUiDTO ingredient, BigDecimal amount, Unit unit) {
        RecipeIngredientUiDTO recipeIngredient = new RecipeIngredientUiDTO();
        recipeIngredient.setIngredient(ingredient);
        recipeIngredient.setAmount(amount);
        recipeIngredient.setUnit(unit);
        return recipeIngredient;
    }
}
