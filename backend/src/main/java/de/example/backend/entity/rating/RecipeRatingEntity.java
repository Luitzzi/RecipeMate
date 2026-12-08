package de.example.backend.entity.rating;

import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table( //
        name = RecipeRatingEntity.tableName, //
        uniqueConstraints = @UniqueConstraint(columnNames = { "owner_id", "recipe_id" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RecipeRatingEntity implements OwnedEntity {
    public static final String tableName = "recipe_ratings";

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private UserEntity owner;

    @NotNull
    private String comment;

    @NotNull
    @Min(1)
    @Max(5)
    private int rating;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    private RecipeEntity recipe;

    @Override
    public String getEntityName() {
        return "Recipe Rating";
    }
}
