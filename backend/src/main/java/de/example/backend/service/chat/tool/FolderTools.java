package de.example.backend.service.chat.tool;

import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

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
}
