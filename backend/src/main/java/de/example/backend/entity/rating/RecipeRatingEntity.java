package de.example.backend.entity.rating;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = RecipeRatingEntity.tableName)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // Required by Hibernate
public class RecipeRatingEntity implements OwnedEntity {
    public static final String tableName = "recipe_ratings";
    public static final int MIN_RATING = 1;
    public static final int MAX_RATING = 5;

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class RecipeRatingId implements Serializable {
        private Long recipeId;
        private UUID ownerId;
    }

    @Setter(AccessLevel.NONE)
    @EmbeddedId
    private RecipeRatingId id = new RecipeRatingId();

    @Setter(AccessLevel.NONE)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    @MapsId("recipeId")
    private RecipeEntity recipe;

    @Setter(AccessLevel.NONE)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    @MapsId("ownerId")
    private UserEntity owner;

    @NotNull
    @Min(MIN_RATING)
    @Max(MAX_RATING)
    private int rating;

    @NotNull
    private String comment;

    @NotNull
    private LocalDate date;

    // rating, comment and date are set by RecipeRatingMapper#update
    public RecipeRatingEntity(RecipeEntity recipe, UserEntity owner) {
        this.recipe = recipe;
        this.owner = owner;
    }

    @Override
    public String getEntityName() {
        return "Recipe Rating";
    }
}
