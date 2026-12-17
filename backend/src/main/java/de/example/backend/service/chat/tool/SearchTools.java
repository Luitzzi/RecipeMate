package de.example.backend.service.chat.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeSummaryAiDTO;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SearchTools {

    private final RecipeService recipeService;
    private final UserService userService;

    @Tool(name = "search-recipes", description = "Searches the recipes the user can see (their own and public ones) "
            + "using the same filters as the recipe search page. Unset/empty fields are not applied, "
            + "so set only the filters the user asked for.")
    public PageUiDTO<RecipeSummaryAiDTO> searchRecipes(
            RecipeFilterUiDTO filter,
            @ToolParam(description = "0-based page number, starts at 0.") int page) {
        UserEntity subject = userService.getCurrentUser();
        return recipeService.searchForAi(filter, subject, page);
    }
}
