package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/recipies")
@RequiredArgsConstructor
@Tag(name = "Recipes", description = "Create, update and delete recipes")
public class RecipeUiController {

    private final RecipeService recipeService;

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Get all recipes for the user")
    public List<RecipeUiDTO> getAll() {
        UserEntity owner = userService.getCurrentUser();
        return recipeService.getAll(owner);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a recipe")
    public ResponseEntity<RecipeUiDTO> get(
            @PathVariable Long id) {
        UserEntity subject = userService.getCurrentUser();
        return recipeService.get(id, subject)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/titles")
    @Operation(summary = "Get the distinct titles of all recipes of an user")
    public List<String> getRecipeTitles(@RequestParam String titlePrefix) {
        UserEntity owner = userService.getCurrentUser();
        return recipeService.getRecipeTitles(titlePrefix, owner);
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Get up to 50 viewable recipes whose title starts with the prefix")
    public List<RecipeUiDTO> getRecipeSuggestions(@RequestParam String titlePrefix) {
        UserEntity subject = userService.getCurrentUser();
        return recipeService.getRecipeSuggestions(titlePrefix, subject);
    }

    @PostMapping("/filter")
    @Operation(summary = "Filter for recipes, ordered from newest to oldest")
    public PageUiDTO<RecipeUiDTO> filter(
            @RequestBody @Valid RecipeFilterUiDTO filter,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        UserEntity owner = userService.getCurrentUser();
        return recipeService.filter(filter, owner, pageable);
    }

    @PostMapping
    @Operation(summary = "Create a recipe")
    public ResponseEntity<RecipeUiDTO> create(@RequestBody @Valid RecipeUiDTO recipeUiDTO) {
        UserEntity owner = userService.getCurrentUser();
        RecipeUiDTO created = recipeService.create(recipeUiDTO, owner);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/copy")
    @Operation(summary = "Create a copy of a recipe with the changes of the DTO. The copy belongs to the current user "
            + "and replaces the recipe in the folder")
    public ResponseEntity<RecipeUiDTO> copyAndModify(
            @PathVariable Long id,
            @RequestParam Long folderId,
            @RequestBody @Valid RecipeUiDTO recipeUiDTO) {
        UserEntity user = userService.getCurrentUser();
        RecipeUiDTO copy = recipeService.copyAndModify(id, recipeUiDTO, folderId, user);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/recipies/{id}")
                .buildAndExpand(copy.getId())
                .toUri();
        return ResponseEntity.created(location).body(copy);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a recipe of the current user. Recipes of others can only be removed from a folder")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        UserEntity user = userService.getCurrentUser();
        recipeService.delete(id, user);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a recipe")
    public RecipeUiDTO update(
            @PathVariable Long id,
            @RequestBody @Valid RecipeUiDTO recipeUiDTO) {
        UserEntity user = userService.getCurrentUser();
        return recipeService.update(id, recipeUiDTO, user);
    }
}
