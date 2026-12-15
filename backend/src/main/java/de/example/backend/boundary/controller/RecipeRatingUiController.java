package de.example.backend.boundary.controller;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.rating.RecipeRatingUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.RecipeRatingService;
import de.example.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/recipies/{recipeId}/ratings")
@RequiredArgsConstructor
@Tag(name = "Recipe Ratings", description = "Read and write ratings of a recipe")
public class RecipeRatingUiController {

    private final RecipeRatingService recipeRatingService;

    private final UserService userService;

    @GetMapping("/")
    @Operation(summary = "Get all ratings of a recipe (paginated)")
    public PageUiDTO<RecipeRatingUiDTO> getAll(
            @PathVariable Long recipeId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        UserEntity subject = userService.getCurrentUser();
        return recipeRatingService.getPage(recipeId, subject, pageable);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current user's rating of a recipe")
    public ResponseEntity<RecipeRatingUiDTO> getOwn(@PathVariable Long recipeId) {
        UserEntity owner = userService.getCurrentUser();
        return recipeRatingService.get(recipeId, owner)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/me")
    @Operation(summary = "Create or update the current user's rating of a recipe")
    public RecipeRatingUiDTO putOwn(@PathVariable Long recipeId, @RequestBody @Valid RecipeRatingUiDTO rating) {
        UserEntity owner = userService.getCurrentUser();
        return recipeRatingService.createOrUpdateRating(recipeId, rating, owner);
    }

    @DeleteMapping("/me")
    @Operation(summary = "Delete the current user's rating of a recipe")
    public ResponseEntity<RecipeRatingUiDTO> deleteOwn(@PathVariable Long recipeId) {
        UserEntity owner = userService.getCurrentUser();
        return recipeRatingService.delete(recipeId, owner)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

}
