package de.example.backend.service.mapper;

import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns a recipe into the German, display ready variables of the template {@code newsletter-recipe}.
 * The labels are the same as in the frontend ({@code messages.properties} is copied from its enum translations).
 * Only strings and lists are used, so the variables can be stored as JSON in the mail history.
 */
@Component
@RequiredArgsConstructor
public class NewsletterMailMapper {

    /**
     * Content id of the embedded recipe image, the template references it as {@code cid:recipe-image}.
     */
    public static final String IMAGE_CONTENT_ID = "recipe-image";

    private static final Locale LOCALE = Locale.GERMAN;

    private final MessageSource messageSource;

    /**
     * @param hasImage true if the image is embedded in the mail, see {@link #IMAGE_CONTENT_ID}
     */
    public Map<String, Object> toVariables(RecipeUiDTO recipe, boolean hasImage, String recipeUrl,
                                           String unsubscribeUrl) {
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("title", recipe.getTitle());
        variables.put("description", recipe.getDescription());
        variables.put("cuisines", recipe.getCuisines().isEmpty() ? "–"
                : recipe.getCuisines().stream()
                        .map(cuisine -> label("cuisine." + cuisine))
                        .sorted()
                        .collect(Collectors.joining(", ")));
        variables.put("diet", label("diet." + recipe.getDiet()));
        variables.put("difficulty", difficultyLabel(recipe.getDifficulty()));
        variables.put("cookTime", messageSource.getMessage("minutes",
                new Object[]{recipe.getCookTimeInMinutes()}, LOCALE));
        variables.put("properties", recipe.getProperties().stream()
                .map(property -> label("recipeProperty." + property))
                .sorted()
                .toList());
        variables.put("recipeUrl", recipeUrl);
        variables.put("unsubscribeUrl", unsubscribeUrl);
        variables.put("hasImage", hasImage);
        return variables;
    }

    private String difficultyLabel(int difficulty) {
        String key = difficulty >= 1 && difficulty <= 3 ? "difficulty." + difficulty : "difficulty.fallback";
        return messageSource.getMessage(key, new Object[]{difficulty}, LOCALE);
    }

    private String label(String key) {
        return messageSource.getMessage(key, null, LOCALE);
    }
}
