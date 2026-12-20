package de.example.backend.service;

import de.example.backend.boundary.dto.mealprep.MealPlanDayPreviewUiDTO;
import de.example.backend.boundary.dto.mealprep.MealPlanDayUiDTO;
import de.example.backend.boundary.dto.mealprep.MealPlanRecipeUiDTO;
import de.example.backend.entity.mealprep.MealPlanDayEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.MealPlanDayRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.service.exception.InvalidMealPlanException;
import de.example.backend.service.mapper.MealPlanDayMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MealPlanService {

    /** Upper limit of the preview, so a request cannot load an arbitrary long range. */
    public static final int MAX_PREVIEW_DAYS = 14;

    private final MealPlanDayMapper mealPlanDayMapper;

    private final MealPlanDayRepository mealPlanDayRepository;

    private final RecipeRepository recipeRepository;

    private final AccessGuard accessGuard;

    /**
     * Returns all planned days in the inclusive range. Days without a plan are not included.
     */
    public List<MealPlanDayUiDTO> getRange(UserEntity owner, LocalDate from, LocalDate to) {
        if (from.isAfter(to))
            throw new InvalidMealPlanException("'from' (" + from + ") must not be after 'to' (" + to + ")");

        return mealPlanDayRepository.findAllByOwnerAndDateBetweenOrderByDate(owner, from, to).stream()
                .map(mealPlanDayMapper::toUiDTO)
                .toList();
    }

    /**
     * Returns the plan of {@code days} consecutive days starting at {@code from}, in date order.
     * Unlike {@link #getRange}, days without a plan are included with an empty recipe list.
     *
     * @throws InvalidMealPlanException If days is not between 1 and {@link #MAX_PREVIEW_DAYS}
     */
    @Transactional
    public List<MealPlanDayPreviewUiDTO> getPreview(UserEntity owner, LocalDate from, int days) {
        if (days < 1 || days > MAX_PREVIEW_DAYS)
            throw new InvalidMealPlanException("'days' (" + days + ") must be between 1 and " + MAX_PREVIEW_DAYS);

        LocalDate to = from.plusDays(days - 1L);
        Map<LocalDate, MealPlanDayEntity> plannedDays = mealPlanDayRepository
                .findWithRecipesByOwnerAndDateBetweenOrderByDate(owner, from, to).stream()
                .collect(Collectors.toMap(MealPlanDayEntity::getDate, Function.identity()));

        return from.datesUntil(to.plusDays(1))
                .map(date -> new MealPlanDayPreviewUiDTO(date, toRecipeUiDTOs(plannedDays.get(date))))
                .toList();
    }

    /**
     * Creates or replaces the plan of a day. An empty day is deleted.
     */
    @Transactional
    public MealPlanDayUiDTO save(MealPlanDayUiDTO dto, UserEntity owner) {
        List<RecipeEntity> recipes = loadViewableRecipes(dto.getRecipeIds(), owner);

        MealPlanDayEntity day = mealPlanDayRepository.findByOwnerAndDate(owner, dto.getDate())
                .orElseGet(() -> {
                    MealPlanDayEntity newDay = new MealPlanDayEntity();
                    newDay.setOwner(owner);
                    newDay.setDate(dto.getDate());
                    return newDay;
                });
        day.replaceRecipes(recipes);

        if (day.isEmpty()) {
            if (day.getId() != null)
                mealPlanDayRepository.delete(day);
        } else if (day.getId() == null) {
            mealPlanDayRepository.persist(day);
        }
        return mealPlanDayMapper.toUiDTO(day);
    }

    /**
     * Removes a recipe from all plans of the user, e.g. because it is deleted. A day without recipes is deleted.
     */
    @Transactional
    public void removeRecipeFromPlans(Long recipeId, UserEntity owner) {
        for (MealPlanDayEntity day : mealPlanDayRepository.findAllByOwnerAndRecipesId(owner, recipeId)) {
            day.replaceRecipes(day.getRecipes().stream()
                    .filter(recipe -> !recipe.getId().equals(recipeId))
                    .toList());
            if (day.isEmpty())
                mealPlanDayRepository.delete(day);
        }
    }

    private List<MealPlanRecipeUiDTO> toRecipeUiDTOs(MealPlanDayEntity day) {
        if (day == null)
            return List.of();
        return day.getRecipes().stream()
                .map(mealPlanDayMapper::toRecipeUiDTO)
                .toList();
    }

    /**
     * Resolves the recipes in the given order. Duplicates are allowed.
     */
    private List<RecipeEntity> loadViewableRecipes(List<Long> recipeIds, UserEntity subject) {
        Map<Long, RecipeEntity> recipesById = recipeRepository.findAllById(recipeIds).stream()
                .collect(Collectors.toMap(RecipeEntity::getId, Function.identity()));

        return recipeIds.stream()
                .map(recipeId -> {
                    RecipeEntity recipe = recipesById.get(recipeId);
                    if (recipe == null)
                        throw new InvalidMealPlanException("Recipe " + recipeId + " does not exist");
                    accessGuard.assertCanView(recipe, subject);
                    return recipe;
                })
                .toList();
    }
}
