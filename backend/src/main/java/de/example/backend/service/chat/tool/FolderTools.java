package de.example.backend.service.chat.tool;

import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import de.example.backend.boundary.dto.folder.FolderUiDTO;
import de.example.backend.boundary.dto.folder.ai.FolderAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.FolderService;
import de.example.backend.service.UserService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class FolderTools {

    private final FolderService folderService;
    private final UserService userService;

    @Tool(name = "list-folders", description = "Lists all of the user's folders (id and name). Use a folder's id as "
            + "RecipeFilterUiDTO.folderId in search-recipes to search within it.")
    public List<FolderAiDTO> listFolders() {
        UserEntity subject = userService.getCurrentUser();
        return folderService.getAllForAi(subject);
    }

    @Tool(name = "create-folder", description = "Creates a new folder with the given name and returns its ID. "
            + "Fails if the user already has a folder with that name.")
    public Long createFolder(@ToolParam(description = "Name of the folder.") String name) {
        UserEntity subject = userService.getCurrentUser();
        FolderUiDTO folder = new FolderUiDTO();
        folder.setName(name);
        return folderService.create(folder, subject).getId();
    }

    @Tool(name = "add-recipe-to-folder", description = "Adds a recipe to one of the user's folders.")
    public void addRecipeToFolder(
            @ToolParam(description = "ID of the folder, e.g. from list-folders or create-folder.") Long folderId,
            @ToolParam(description = "ID of the recipe to add.") Long recipeId) {
        UserEntity subject = userService.getCurrentUser();
        folderService.addRecipe(folderId, recipeId, subject);
    }
}
