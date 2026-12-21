package de.example.backend.boundary.dto.shoppinglist;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.entity.recipe.Unit;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Either the ingredient or the name (free text) is set, never both.
 */
@Getter
@Setter
@NoArgsConstructor
public class ShoppingListItemUiDTO {

    @Nullable
    private Long id;

    @Valid
    @Nullable
    private IngredientUiDTO ingredient;

    @Nullable
    @Size(max = 255)
    private String name;

    @Nullable
    @PositiveOrZero
    private BigDecimal amount;

    @Nullable
    private Unit unit;

    private boolean checked;
}
