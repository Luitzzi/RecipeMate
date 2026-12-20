package de.example.backend.entity.recipe;

import de.example.backend.entity.ingredient.IngredientEntity;
import jakarta.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
public class IngredientEntityWithAmount {

    private IngredientEntity ingredient;

    @Nullable
    private BigDecimal amount;

    private Unit unit;

    public void setAmount(@Nullable BigDecimal amount) {
        if (amount != null &&
                amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must be positive or zero");
        }
        this.amount = amount;
    }
}
