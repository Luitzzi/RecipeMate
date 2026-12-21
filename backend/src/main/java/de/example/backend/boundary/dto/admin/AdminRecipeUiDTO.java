package de.example.backend.boundary.dto.admin;

import de.example.backend.entity.recipe.Diet;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Summary of a recipe in the admin overview of a user's recipes.
 * Read-only: admins see the recipes, they do not edit them.
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRecipeUiDTO {

    @NotNull
    private Long id;

    @NotNull
    private String title;

    @NotNull
    private String description;

    @NotNull
    private Diet diet;

    @NotNull
    private Integer cookTimeInMinutes;

    @NotNull
    private Integer difficulty;
}
