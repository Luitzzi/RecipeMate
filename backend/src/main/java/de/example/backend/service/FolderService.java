package de.example.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.folder.FolderUiDTO;
import de.example.backend.boundary.dto.folder.ai.FolderAiDTO;
import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.FolderRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.service.exception.AlreadyExistsException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.mapper.FolderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository folderRepository;
    private final FolderMapper folderMapper;

    private final RecipeRepository recipeRepository;
    private final AccessGuard accessGuard;

    private void assertFolderNameUnique(String name, UserEntity subject) {
        if (folderRepository.existsByNameAndOwner(name, subject))
            throw new AlreadyExistsException("Folder with name '" + name + "'");
    }

    @Transactional(readOnly = true)
    public Optional<FolderUiDTO> get(Long id, UserEntity subject) {
        return folderRepository.findById(id)
                .map(folder -> {
                    accessGuard.assertCanView(folder, subject);
                    return folderMapper.toDTO(folder);
                });
    }

    @Transactional(readOnly = true)
    public PageUiDTO<FolderUiDTO> getPage(UserEntity subject, Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageUiDTO.from(folderRepository.findAllByOwnerOrderByNameAsc(subject, unsorted)
                .map(folderMapper::toDTO));
    }

    /**
     * All of the user's folders for Mate, unpaginated. There is no "public
     * folder" concept ({@link FolderEntity#getOwner()} is never null), so
     * "owned by subject" is the complete access rule.
     */
    @Transactional(readOnly = true)
    public List<FolderAiDTO> getAllForAi(UserEntity subject) {
        return folderRepository.findAllByOwner(subject).stream()
                .map(folderMapper::toAiDTO)
                .toList();
    }

    @Transactional
    public FolderUiDTO create(FolderUiDTO folder, UserEntity subject) {
        assertFolderNameUnique(folder.getName(), subject);
        FolderEntity entity = folderMapper.toEntity(folder, subject);
        entity.activateImage();
        FolderEntity savedEntity = folderRepository.persist(entity);
        return folderMapper.toDTO(savedEntity);
    }

    @Transactional
    public Optional<FolderUiDTO> delete(Long id, UserEntity subject) {
        return folderRepository.findById(id)
                .map(folder -> {
                    accessGuard.assertCanModify(folder, subject);
                    FolderUiDTO deleted = folderMapper.toDTO(folder);
                    folder.setImage(null); // Detach the image so it does not reference the deleted folder
                    folderRepository.delete(folder);
                    return deleted;
                });
    }

    @Transactional
    public Optional<FolderUiDTO> update(FolderUiDTO folder, UserEntity subject) {
        return folderRepository.findById(folder.getId())
                .map(existingFolder -> {
                    accessGuard.assertCanModify(existingFolder, subject);
                    if (!existingFolder.getName().equals(folder.getName()))
                        assertFolderNameUnique(folder.getName(), subject);

                    folderMapper.updateEntity(folder, existingFolder, subject);
                    existingFolder.activateImage();
                    return folderMapper.toDTO(existingFolder);

                    // Note: No need to call persist(), as the entity is already managed and will be
                    // updated automatically due to `@Transactional`
                });
    }

    @Transactional
    public void addRecipe(Long folderId, Long recipeId, UserEntity subject) {
        FolderEntity folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new NotFoundException("Folder with ID " + folderId));
        accessGuard.assertCanModify(folder, subject);

        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, subject);

        folder.addRecipe(recipe);
        folderRepository.persist(folder);
    }

    /**
     * Removes a recipe from all folders of the user, e.g. because it is deleted.
     */
    @Transactional
    public void removeRecipeFromFolders(RecipeEntity recipe, UserEntity subject) {
        folderRepository.findAllByRecipesIdAndOwner(recipe.getId(), subject).forEach(folder -> {
            accessGuard.assertCanModify(folder, subject);
            folder.removeRecipe(recipe);
        });
    }

    @Transactional
    public void removeRecipe(Long folderId, Long recipeId, UserEntity subject) {
        FolderEntity folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new NotFoundException("Folder with ID " + folderId));
        accessGuard.assertCanModify(folder, subject);

        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, subject);

        folder.removeRecipe(recipe);
        folderRepository.persist(folder);
    }

    /**
     * Deletes all folders of the owner (account deletion). Their images are detached and thereby marked as deleted.
     */
    @Transactional
    public void deleteAllOwnedBy(UserEntity owner) {
        List<FolderEntity> folders = folderRepository.findAllByOwner(owner);
        for (FolderEntity folder : folders) {
            accessGuard.assertCanModify(folder, owner);
            folder.setImage(null);
        }
        folderRepository.deleteAll(folders);
        log.info("Deleted {} folders of user {}", folders.size(), owner.getId());
    }
}
