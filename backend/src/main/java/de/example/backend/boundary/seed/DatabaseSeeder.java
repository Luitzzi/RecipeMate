package de.example.backend.boundary.seed;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.rating.RecipeRatingUiDTO;
import de.example.backend.boundary.dto.recipe.*;
import de.example.backend.boundary.dto.recipe.ui.RecipeIngredientUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.recipe.*;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.*;
import de.example.backend.service.image_storage.ImageStorageService;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Create the test users and public test recipes (without owner, each with the test image and some example ratings)
 * if they do not exist yet.
 * Create the ingredient standing data if no data is in the ingredients table
 * yet.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSeeder implements ApplicationRunner {

    private static final String INGREDIENT_CSV = "db/ingredients.csv";
    private static final String TEST_IMAGE = "lasange-test-image.jpg";
    private static final String TEST_IMAGE_CONTENT_TYPE = "image/jpeg";
    private final List<String> TEST_TITLES = List.of(
            "Lasagne Bolognese",
            "Spaghetti Carbonara",
            "Tiramisu",
            "Gulasch",
            "Pfannkuchen",
            "Flammkuchen",
            "Käsespätzle",
            "Tomatensuppe",
            "Butter Chicken",
            "Ratatouille"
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
    private final RecipeRatingService recipeRatingService;
    private final ImageStorageService imageStorageService;

    /** Off in the tests: there the image storage is mocked, so the test images cannot be verified. */
    @Value("${recipemate.seed.public-recipes:true}")
    private boolean seedPublicRecipes;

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
        if (!seedPublicRecipes) {
            log.info("Seeding the test recipes is disabled. Skip creating the test recipes.");
        } else if (!recipeService.hasPublicRecipes()) {
            List<RecipeUiDTO> testRecipes = getTestRecipes();
            List<String> imageKeys = uploadTestImages();
            for (int i = 0; i < imageKeys.size(); i++) {
                testRecipes.get(i).getImageKeys().add(imageKeys.get(i));
            }
            List<RecipeUiDTO> createdRecipes = recipeService.createPublic(testRecipes, UserService.TEST_USER);
            log.info("Seeded {} public mock recipes with id from {} to {}",
                    NUM_TEST_RECIPES,
                    createdRecipes.getFirst().getId(),
                    createdRecipes.getLast().getId());
            int createdRatings = seedTestRatings(createdRecipes);
            log.info("Seeded {} mock recipe ratings", createdRatings);
        } else {
            log.info("Public recipes already exist. Skip creating the test recipes.");
        }
    }

    /**
     * Uploads the test image once per mock recipe, so every recipe has its own image.
     * Without a reachable image storage (e.g. in the CI) the recipes are seeded without images.
     *
     * @return Keys of the uploaded images, one per recipe, or an empty list if the upload failed
     */
    private List<String> uploadTestImages() {
        try {
            byte[] image = new ClassPathResource(TEST_IMAGE).getContentAsByteArray();
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < NUM_TEST_RECIPES; i++) {
                keys.add(imageStorageService.storeImage(image, TEST_IMAGE_CONTENT_TYPE, UserService.TEST_USER));
            }
            return keys;
        } catch (IOException | RuntimeException e) {
            log.warn("Could not upload the test images, seeding the recipes without images", e);
            return List.of();
        }
    }

    /**
     * Rates the test recipes by both test users with varying ratings.
     * The last recipes stay unrated, so recipes without a rating are covered as well.
     *
     * @return Number of created ratings
     */
    private int seedTestRatings(List<RecipeUiDTO> recipes) {
        // {recipe index, rating by TEST_USER (0 = none), rating by TEST_USER_2 (0 = none)}
        int[][] ratings = {
                {0, 5, 4},
                {1, 4, 5},
                {2, 5, 5},
                {3, 3, 4},
                {4, 4, 0},
                {5, 2, 3},
                {6, 0, 1},
                {7, 3, 0},
        };
        int created = 0;
        for (int[] row : ratings) {
            Long recipeId = recipes.get(row[0]).getId();
            if (row[1] > 0) {
                rate(recipeId, UserService.TEST_USER, row[1], row[0]);
                created++;
            }
            if (row[2] > 0) {
                rate(recipeId, UserService.TEST_USER_2, row[2], row[0] + 3);
                created++;
            }
        }
        return created;
    }

    private void rate(Long recipeId, UserEntity owner, int rating, int daysAgo) {
        RecipeRatingUiDTO dto = new RecipeRatingUiDTO();
        dto.setRating(rating);
        dto.setComment(ratingComment(rating));
        dto.setDate(LocalDate.now().minusDays(daysAgo));
        dto.setRecipeId(recipeId);
        recipeRatingService.createOrUpdateRating(recipeId, dto, owner);
    }

    private String ratingComment(int rating) {
        return switch (rating) {
            case 5 -> "Absolutely delicious, will cook it again!";
            case 4 -> "Very tasty, only needed a bit more seasoning.";
            case 3 -> "Good, but nothing special.";
            case 2 -> "Took longer than expected and was a bit bland.";
            default -> "Did not work out for me at all.";
        };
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
