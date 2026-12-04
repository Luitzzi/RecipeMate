package de.example.backend.boundary.seed;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.recipe.*;
import de.example.backend.boundary.dto.recipe.ui.RecipeIngredientUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.*;
import de.example.backend.service.*;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Create a test user and a recipe for him if he does not exist yet.
 * Create the ingredient standing data if no data is in the ingredients table
 * yet.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSeeder implements ApplicationRunner {

    private static final String INGREDIENT_CSV = "db/ingredients.csv";
    private final List<String> TEST_TITLES = List.of(
            "a",
            "ax",
            "AB",
            "aaa",
            "aab",
            "abc",
            "a_b",
            "a%c",
            "Äa",
            "a b",
            "Aioli",
            "Apfelkuchen",
            "Avocado-Toast",
            "Apfelstrudel mit Vanillesoße",
            "Arancini mit Mozzarella",
            "Auberginen-Lasagne",
            "Bananenbrot",
            "Bratkartoffeln",
            "Blumenkohl-Curry",
            "Butter Chicken",
            "Chili con Carne",
            "Caesar Salad",
            "Dampfnudeln",
            "Erbsensuppe",
            "Flammkuchen",
            "Frikadellen",
            "Gulasch",
            "Gemüse-Risotto",
            "Hähnchen-Tikka-Masala",
            "Hummus",
            "Kartoffelsalat",
            "Käsespätzle",
            "Kürbissuppe",
            "Linsen-Dal",
            "Lasagne Bolognese",
            "Maultaschen",
            "Minestrone",
            "Nudelauflauf",
            "Ofengemüse",
            "Pfannkuchen",
            "Pad Thai",
            "Ratatouille",
            "Rinderrouladen",
            "Schokoladenkuchen",
            "Shakshuka",
            "Spaghetti Carbonara",
            "Tiramisu",
            "Tomatensuppe",
            "Waffeln",
            "Zwiebelkuchen"
    );
    private final int NUM_TEST_RECIPES = TEST_TITLES.size();

    // Rotated over the test recipes, so every feed section and filter has matching recipes
    private static final List<Set<RecipeProperty>> TEST_PROPERTIES = List.of(
            Set.of(RecipeProperty.DINNER, RecipeProperty.MAIN_COURSE, RecipeProperty.HIGH_PROTEIN),
            Set.of(RecipeProperty.BREAKFAST, RecipeProperty.QUICK),
            Set.of(RecipeProperty.DESSERT, RecipeProperty.BAKED_GOODS),
            Set.of(RecipeProperty.LUNCH, RecipeProperty.MAIN_COURSE, RecipeProperty.QUICK),
            Set.of(RecipeProperty.SOUP, RecipeProperty.COMFORT_FOOD),
            Set.of(RecipeProperty.BREAKFAST, RecipeProperty.HEALTHY),
            Set.of(RecipeProperty.DESSERT, RecipeProperty.QUICK));
    private static final List<Cuisine> TEST_CUISINES = List.of(
            Cuisine.MEDITERRANEAN, Cuisine.GERMAN, Cuisine.ITALIAN, Cuisine.INDIAN, Cuisine.THAI);

    private final UserService userService;
    private final IngredientService ingredientService;
    private final RecipeService recipeService;

    @Transactional
    @Override
    public void run(ApplicationArguments args) {
        log.info("Seeding the database...");

        log.info("Try to create the test users...");
        userService.createTestUsersIfMissing();

        log.info("Try to create the ingredients standing data...");
        if (ingredientService.doesIngredientsExist()) {
            log.info("Ingredients already exist, skip seeding");
        } else {
            int createdIngredients = ingredientService
                    .importStandingDataIngredients(new ClassPathResource(INGREDIENT_CSV));
            if (createdIngredients > 0)
                log.info("Seeded {} standing data ingredients", createdIngredients);
        }

        log.info("Try creating the test recipes...");
        if (!recipeService.hasRecipes(UserService.TEST_USER)) {
            List<RecipeUiDTO> testRecipes = getTestRecipes();
            List<RecipeUiDTO> createdRecipes = recipeService.createAll(testRecipes, UserService.TEST_USER);
            log.info("Seeded {} mock recipes with id from {} to {} for user {}",
                    NUM_TEST_RECIPES,
                    createdRecipes.getFirst().getId(),
                    createdRecipes.getLast().getId(),
                    UserService.TEST_USER.getId());
        } else {
            log.info("The test user already has a recipe. Skip creating the test recipe.");
        }
    }

    private List<RecipeUiDTO> getTestRecipes() {
        List<RecipeUiDTO> testRecipes = new ArrayList<>();
        for (int i = 0; i < NUM_TEST_RECIPES; i++) {
            testRecipes.add(testRecipe(TEST_TITLES.get(i), i));
        }
        return testRecipes;
    }

    private RecipeUiDTO testRecipe(String title, int index) {
        RecipeUiDTO recipe = new RecipeUiDTO();
        recipe.setTitle(title);
        recipe.setDescription("Seared chicken breast and crispy rosemary potatoes from the oven.");
        recipe.setLanguage(Language.EN);
        recipe.setCookTimeInMinutes(55);
        recipe.setDifficulty(2);
        recipe.setDiet(Diet.OMNIVORE);
        recipe.setNote("Mock recipe created by the database seeder.");

        recipe.getIngredients().add(ingredient("Potato", new BigDecimal("800"), Unit.GRAM));
        recipe.getIngredients().add(ingredient("Chicken Breast", new BigDecimal("2"), Unit.PIECE));
        recipe.getIngredients().add(ingredient("Garlic", new BigDecimal("3"), Unit.CLOVE));
        recipe.getIngredients().add(ingredient("Rosemary", new BigDecimal("2"), Unit.SPRING));
        recipe.getIngredients().add(ingredient("Olive Oil", new BigDecimal("3"), Unit.TABLESPOON));
        recipe.getIngredients().add(ingredient("Salt", null, Unit.TO_TASTE));
        recipe.getIngredients().add(ingredient("Black Pepper", null, Unit.TO_TASTE));

        recipe.getSteps().add(prepareStep(
                "Cut the potatoes into wedges, press the garlic and pluck the rosemary needles."));
        recipe.getSteps().add(ovenStep(
                "Toss the potatoes with olive oil, rosemary, salt and pepper and roast them until golden.",
                200, OvenStepEntity.OvenMode.CIRCULATING_AIR, 35 * 60, true));
        recipe.getSteps().add(stoveStep(
                "Season the chicken and sear it in olive oil with the garlic for 6 minutes per side.",
                StoveStepEntity.HeatLevel.MEDIUM));
        recipe.getSteps().add(prepareStep(
                "Slice the chicken and serve it on top of the potatoes."));

        recipe.getCuisines().add(TEST_CUISINES.get(index % TEST_CUISINES.size()));
        recipe.getProperties().addAll(TEST_PROPERTIES.get(index % TEST_PROPERTIES.size()));
        return recipe;
    }

    private RecipeIngredientUiDTO ingredient(String englishName, BigDecimal amount, Unit unit) {
        IngredientUiDTO ingredient = new IngredientUiDTO();
        ingredient.setId(ingredientService.getStandingDataByEnglishName(englishName).getId());

        RecipeIngredientUiDTO recipeIngredient = new RecipeIngredientUiDTO();
        recipeIngredient.setIngredient(ingredient);
        recipeIngredient.setAmount(amount);
        recipeIngredient.setUnit(unit);
        return recipeIngredient;
    }

    private RecipeStepDTO prepareStep(String description) {
        PrepareStepDTO step = new PrepareStepDTO();
        step.setDescription(description);
        return step;
    }

    private RecipeStepDTO ovenStep(
            String description, int temperatureC, OvenStepEntity.OvenMode ovenMode,
            int durationSeconds, boolean preheat) {
        OvenStepDTO step = new OvenStepDTO();
        step.setDescription(description);
        step.setTemperatureC(temperatureC);
        step.setOvenMode(ovenMode);
        step.setDurationSeconds(durationSeconds);
        step.setPreheat(preheat);
        return step;
    }

    private RecipeStepDTO stoveStep(String description, StoveStepEntity.HeatLevel heatLevel) {
        StoveStepDTO step = new StoveStepDTO();
        step.setDescription(description);
        step.setHeatLevel(heatLevel);
        return step;
    }
}
