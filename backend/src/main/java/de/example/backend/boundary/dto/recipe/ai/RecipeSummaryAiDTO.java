package de.example.backend.boundary.dto.recipe.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import de.example.backend.entity.recipe.Cuisine;
import de.example.backend.entity.recipe.Diet;
import de.example.backend.entity.recipe.RecipeProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/**
 * Lean recipe representation for search results: no steps or ingredients, to
 * keep the token cost of a result list low.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecipeSummaryAiDTO {

    private Long id;

    private String title;

    private String description;

    private Integer cookTimeInMinutes;

    @JsonPropertyDescription("1 = very easy, 4 = very hard")
    private Integer difficulty;

    private Diet diet;

    private Set<Cuisine> cuisines = new HashSet<>();

    private Set<RecipeProperty> properties = new HashSet<>();
}
