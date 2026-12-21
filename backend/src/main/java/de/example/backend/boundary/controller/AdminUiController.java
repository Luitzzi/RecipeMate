package de.example.backend.boundary.controller;

import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.admin.AdminRecipeUiDTO;
import de.example.backend.boundary.dto.admin.AdminUserUiDTO;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Read-only overviews for admins. Only users with the Keycloak realm role "admin"
 * reach these endpoints (see SecurityConfig), all others get 403.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Overview of all users and their recipes (admin role only)")
public class AdminUiController {

    private final UserService userService;
    private final RecipeService recipeService;

    @GetMapping("/users")
    @Operation(summary = "Get a page of all users, ordered by username")
    public PageUiDTO<AdminUserUiDTO> getUsers(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return userService.getPageForAdmin(pageable);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get one user")
    public AdminUserUiDTO getUser(@PathVariable UUID userId) {
        return userService.getForAdmin(userId);
    }

    @GetMapping("/users/{userId}/recipes")
    @Operation(summary = "Get a page of the recipes of a user, newest first")
    public PageUiDTO<AdminRecipeUiDTO> getRecipesOfUser(
            @PathVariable UUID userId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return recipeService.getPageOfOwnerForAdmin(userId, pageable);
    }
}
