package de.example.backend.service;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.admin.AdminRecipeUiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.recipe.RecipeIngredientEntity;
import de.example.backend.repository.FolderRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.repository.query.RecipeQueries;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.mapper.RecipeMapper;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeService {

    private final RecipeMapper recipeMapper;

    private final IngredientService ingredientService;

    private final RecipeRepository recipeRepository;

    private final RecipeQueries recipeQueries;

    private final FolderRepository folderRepository;

    private final AccessGuard accessGuard;

    public List<RecipeUiDTO> getAll(UserEntity user) {
        return recipeRepository.findAllByOwner(user).stream()
                .map(recipe -> recipeMapper.toUiDTO(recipe))
                .toList();
    }

    public PageUiDTO<RecipeUiDTO> filter(RecipeFilterUiDTO filter, UserEntity user, Pageable pageable) {
        if (filter.getFolderId() != null) {
            FolderEntity folder = folderRepository.findById(filter.getFolderId())
                    .orElseThrow(() -> new NotFoundException("Folder with ID " + filter.getFolderId()));
            accessGuard.assertCanView(folder, user);
        }
        return PageUiDTO.from(recipeQueries.findPageViewableMatchingFilter(filter, user, pageable)
                .map(recipeMapper::toUiDTO));
    }

    public List<String> getRecipeTitles(String prefix, UserEntity owner) {
        return recipeQueries.findTop50DistinctTitlesStartingWithAndLowDistanceTo(prefix, owner);
    }

    public boolean hasRecipes(UserEntity user) {
        return recipeRepository.existsByOwnerId(user.getId());
    }

    public Optional<RecipeUiDTO> get(Long id, UserEntity subject) {
        return recipeRepository.findById(id)
                .map(recipe -> {
                    accessGuard.assertCanView(recipe, subject);
                    return recipeMapper.toUiDTO(recipe);
                });
    }

    public Optional<RecipeAiDTO> getForAi(Long id, UserEntity subject) {
        return recipeRepository.findById(id)
                .map(recipe -> {
                    accessGuard.assertCanView(recipe, subject);
                    return recipeMapper.toAiDTO(recipe);
                });
    }

    public boolean hasPublicRecipes() {
        return recipeRepository.existsByOwnerIsNull();
    }

    @Transactional
    public RecipeUiDTO create(RecipeUiDTO recipeUiDTO, UserEntity owner) {
        RecipeEntity recipeEntity = recipeMapper.toEntity(recipeUiDTO, owner, null);
        assertCanViewIngredients(recipeEntity, owner);
        List<IngredientEntity> customIngredients = filterForCustomIngredients(recipeEntity.getIngredients());
        ingredientService.createAll(customIngredients);
        RecipeEntity created = recipeRepository.persist(recipeEntity);
        return recipeMapper.toUiDTO(created);
    }

    /**
     * Creates recipes without owner. They are visible to all users and can be
     * modified by nobody (see {@link OwnedEntity}).
     * <p>
     * Only for seeded standing data. All other create methods require an owner,
     * so a missing owner can never publish a recipe by accident.
     */
    public List<RecipeUiDTO> createPublic(List<RecipeUiDTO> recipes) {
        return createAll(recipes, null);
    }

    private List<RecipeUiDTO> createAll(List<RecipeUiDTO> recipes, @Nullable UserEntity owner) {
        List<RecipeEntity> recipeEntities = recipes.stream()
                .map(recipe -> recipeMapper.toEntity(recipe, owner, recipe.getSourceUrl()))
                .toList();
        List<RecipeIngredientEntity> recipeIngredients = recipeEntities.stream()
                .flatMap(recipe -> recipe.getIngredients().stream())
                .toList();
        List<IngredientEntity> customIngredients = filterForCustomIngredients(recipeIngredients);
        ingredientService.createAll(customIngredients);

        Collection<RecipeEntity> createdRecipes = recipeRepository.persistAll(recipeEntities);
        return createdRecipes.stream()
                .map(recipeMapper::toUiDTO)
                .toList();
    }

    @Transactional
    public Long createFromAi(RecipeAiDTO recipeAiDTO, UserEntity owner) {
        RecipeEntity recipeEntity = recipeMapper.toEntity(recipeAiDTO, owner);
        List<IngredientEntity> customIngredients = filterForCustomIngredients(recipeEntity.getIngredients());
        ingredientService.createAll(customIngredients);
        RecipeEntity created = recipeRepository.persist(recipeEntity);
        return created.getId();
    }

    private void assertCanViewIngredients(RecipeEntity recipe, UserEntity subject) {
        recipe.getIngredients().stream()
                .map(RecipeIngredientEntity::getIngredient)
                .filter(ingredient -> ingredient.getId() != null)
                .forEach(ingredient -> accessGuard.assertCanView(ingredient, subject));
    }

    private List<IngredientEntity> filterForCustomIngredients(List<RecipeIngredientEntity> recipeIngredients) {
        return recipeIngredients.stream()
                .map(RecipeIngredientEntity::getIngredient)
                .filter(ingredient -> ingredient.getId() == null)
                .toList();
    }

    /**
     * Recipes of one user for the admin overview, newest first.
     * Only reachable for admins (see SecurityConfig), therefore no AccessGuard.
     */
    @Transactional(readOnly = true)
    public PageUiDTO<AdminRecipeUiDTO> getPageOfOwnerForAdmin(UUID ownerId, Pageable pageable) {
        // Unsorted on purpose: the order is fixed in the repository method
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageUiDTO.from(recipeRepository.findAllByOwnerIdOrderByIdDesc(ownerId, unsorted)
                .map(recipeMapper::toAdminUiDTO));
    }

    /**
     * Number of recipes per owner. Owners without recipes are missing in the map.
     */
    @Transactional(readOnly = true)
    public Map<UUID, Long> countByOwners(Collection<UUID> ownerIds) {
        if (ownerIds.isEmpty()) {
            return Map.of();
        }
        return recipeRepository.countByOwnerIds(ownerIds).stream()
                .collect(Collectors.toMap(
                        RecipeRepository.RecipeCountByOwner::getOwnerId,
                        RecipeRepository.RecipeCountByOwner::getRecipeCount));
    }

    /**
     * Deletes all recipes of the owner (account deletion). Their images are detached and thereby marked as deleted,
     * steps and ingredient entries are deleted by cascade, folder entries by the foreign key.
     */
    @Transactional
    public void deleteAllOwnedBy(UserEntity owner) {
        List<RecipeEntity> recipes = recipeRepository.findAllByOwner(owner);
        for (RecipeEntity recipe : recipes) {
            accessGuard.assertCanModify(recipe, owner);
            recipe.getImages().stream()
                    .map(ImageEntity::getKey)
                    .toList()
                    .forEach(recipe::removeImage);
        }
        recipeRepository.deleteAll(recipes);
        log.info("Deleted {} recipes of user {}", recipes.size(), owner.getId());
    }
}
