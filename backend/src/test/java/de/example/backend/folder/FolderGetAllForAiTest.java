package de.example.backend.folder;

import de.example.backend.boundary.dto.folder.FolderUiDTO;
import de.example.backend.boundary.dto.folder.ai.FolderAiDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * list-folders tool backing method: own folders only, unpaginated.
 */
public class FolderGetAllForAiTest extends AbstractFolderTest {

    @Test
    void getAllForAi_returnsOwnFolders_excludesForeign() {
        createFolder("Desserts", owner);
        createFolder("Pasta", owner);
        createFolder("Foreign", otherUser);
        dataSchemaTestUtils.flushAndClear();

        List<FolderAiDTO> folders = folderService.getAllForAi(owner);

        assertThat(folders)
                .extracting(FolderAiDTO::getName)
                .containsExactlyInAnyOrder("Desserts", "Pasta");
    }

    @Test
    void getAllForAi_mapsIdAndName() {
        FolderUiDTO created = createFolder("Desserts", owner);
        dataSchemaTestUtils.flushAndClear();

        FolderAiDTO folder = folderService.getAllForAi(owner).getFirst();

        assertThat(folder.getId()).isEqualTo(created.getId());
        assertThat(folder.getName()).isEqualTo("Desserts");
    }
}
