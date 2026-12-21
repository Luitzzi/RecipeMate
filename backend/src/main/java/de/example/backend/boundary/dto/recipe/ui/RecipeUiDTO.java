package de.example.backend.boundary.dto.recipe.ui;

import de.example.backend.boundary.dto.recipe.RecipeDTO;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RecipeUiDTO extends RecipeDTO {

    @Nullable
    private Long id;

    /**
     * Whether the current user can modify the recipe, otherwise only copy it.
     * Only set if recipes are loaded for a user (single recipe, search), ignored in requests.
     */
    @Nullable
    private Boolean editable;

    // Note: The order of the list defines the position
    @NotNull
    private List<@Valid @NotNull RecipeIngredientUiDTO> ingredients = new ArrayList<>();
@Nullable
    private Float averageRating;
}
