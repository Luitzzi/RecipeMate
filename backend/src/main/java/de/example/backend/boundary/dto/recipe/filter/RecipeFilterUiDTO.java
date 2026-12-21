package de.example.backend.boundary.dto.recipe.filter;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import de.example.backend.entity.Language;
import de.example.backend.entity.recipe.Cuisine;
import de.example.backend.entity.recipe.Diet;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.recipe.RecipeProperty;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Search criteria for recipes. A criterion that is null or empty is not
 * applied.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecipeFilterUiDTO {

    @JsonPropertyDescription("Part of the title, case is ignored. E.g. 'carbonara' finds 'Spaghetti Carbonara'.")
    @Nullable
    private String title;

    @JsonPropertyDescription("Language the recipe is written in. Set only if the user explicitly asks for recipes in one language, not because of the chat language.")
    @Nullable
    private Language language;

    @JsonPropertyDescription("Ingredient IDs; the recipe must contain all of them.")
    @NotNull
    private List<@NotNull Long> ingredientIds = new ArrayList<>();

    @JsonPropertyDescription("Diet the recipe must fit, e.g. VEGETARIAN also finds vegan recipes.")
    @Nullable
    private Diet diet;

    @JsonPropertyDescription("Maximum cook time in minutes.")
    @Nullable
    @PositiveOrZero
    private Integer maxCookTimeInMinutes;

    @JsonPropertyDescription("Maximum difficulty, from 1 (easiest) to 4 (hardest).")
    @Nullable
    @Min(RecipeEntity.DIFFICULTY_MIN)
    @Max(RecipeEntity.DIFFICULTY_MAX)
    private Integer maxDifficulty;

    @JsonPropertyDescription("The recipe must have at least one of these cuisines.")
    @NotNull
    private Set<@NotNull Cuisine> cuisines = new HashSet<>();

    @JsonPropertyDescription("The recipe must have all of these properties.")
    @NotNull
    private Set<@NotNull RecipeProperty> properties = new HashSet<>();

    @JsonPropertyDescription("ID of one of the user's folders (from list-folders); only recipes in this folder.")
    @Nullable
    private Long folderId;

}
