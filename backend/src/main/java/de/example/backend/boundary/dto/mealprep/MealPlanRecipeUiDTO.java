package de.example.backend.boundary.dto.mealprep;

import lombok.AllArgsConstructor;
import lombok.Getter;

/* Compact recipe of a planned day, e.g. for the week preview in the feed */
@Getter
@AllArgsConstructor
public class MealPlanRecipeUiDTO {

    private final Long id;

    private final String title;

    private final Integer cookTimeInMinutes;
}
