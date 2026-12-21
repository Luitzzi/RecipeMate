package de.example.backend.boundary.dto.recipe.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import de.example.backend.boundary.dto.recipe.RecipeIngredientValuesDTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeIngredientAiValuesDTO extends RecipeIngredientValuesDTO {

    @NotBlank
    @JsonPropertyDescription("Name of the ingredient, e.g. \"onion\". Matched against the known ingredients")
    private String name;
}
