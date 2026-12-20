package de.example.backend.entity.recipe;

import de.example.backend.entity.ingredient.IngredientEntity;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Table(name = RecipeIngredientEntity.tableName)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // Required by Hibernate
public class RecipeIngredientEntity {
    public static final String tableName = "recipe_ingredient";

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class RecipeIngredientId implements Serializable {
        private Long recipeId;
        private Long ingredientId;
    }

    @Setter(AccessLevel.NONE)
    @EmbeddedId
    private RecipeIngredientId id = new RecipeIngredientId();

    @Setter(AccessLevel.NONE)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    @MapsId("recipeId")
    private RecipeEntity recipe;

    @Setter(AccessLevel.NONE)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ingredient_id")
    @MapsId("ingredientId")
    private IngredientEntity ingredient;

    @Setter(AccessLevel.NONE)
    @Nullable
    @PositiveOrZero
    private BigDecimal amount;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Setter(AccessLevel.PACKAGE) // Only RecipeBE or update sets the position
    @Column(nullable = false)
    private Integer position;

    private void setAmount(@Nullable BigDecimal amount) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Amount must be positive or zero");
        this.amount = amount;
    }

    public void update(@Nullable BigDecimal amount, Unit unit, int position) {
        setAmount(amount);
        setUnit(unit);
        setPosition(position);
    }

    // Only RecipeEntity creates its ingredients, so recipe stays consistent.
    // The position must already be final, otherwise reindex afterwards.
    RecipeIngredientEntity(RecipeEntity recipe, IngredientEntity ingredient,
                           @Nullable BigDecimal amount, Unit unit, int position) {
        this.recipe = recipe;
        this.ingredient = ingredient;
        this.amount = amount;
        this.unit = unit;
        this.position = position;
    }
}
