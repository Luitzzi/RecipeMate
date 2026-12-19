package de.example.backend.boundary.dto.mealprep;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

/* Read-only plan of one day with its recipes in display order. Empty if nothing is planned */
@Getter
@AllArgsConstructor
public class MealPlanDayPreviewUiDTO {

    private final LocalDate date;

    private final List<MealPlanRecipeUiDTO> recipes;
}
