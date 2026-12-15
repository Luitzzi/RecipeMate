package de.example.backend.boundary.dto.rating;

import java.time.LocalDate;

import de.example.backend.entity.rating.RecipeRatingEntity;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeRatingUiDTO {

    @NotNull
    @Min(RecipeRatingEntity.MIN_RATING)
    @Max(RecipeRatingEntity.MAX_RATING)
    private int rating;

    @NotNull
    private String comment;

    @NotNull
    private LocalDate date;

    @NotNull
    private Long recipeId;

    @Nullable
    String username;

}
