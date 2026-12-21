package de.example.backend.service;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.admin.AdminRecipeUiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeSummaryAiDTO;
import de.example.backend.boundary.dto.recipe.filter.RecipeFilterUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeIngredientUiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.authz.OwnedEntity;
import de.example.backend.entity.folder.FolderEntity;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.recipe.RecipeStepEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.IngredientEntityWithAmount;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.recipe.RecipeIngredientEntity;
import de.example.backend.repository.FolderRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.repository.query.RecipeQueries;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.image_storage.ImageStorageService;
import de.example.backend.service.mapper.IngredientMapper;
import de.example.backend.service.mapper.RecipeMapper;
import de.example.backend.service.mapper.RecipeStepMapper;
import jakarta.annotation.Nullable;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.SetUtils;
import org.springframework.data.domain.Page;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeService {

    public static Long OWN_RECIPES_FOLDER_ID = -1L;

    private static final int AI_SEARCH_PAGE_SIZE = 10;

    private final RecipeMapper recipeMapper;

    private final IngredientService ingredientService;

    private final RecipeRepository recipeRepository;

    private final RecipeQueries recipeQueries;

    private final FolderRepository folderRepository;

    private final AccessGuard accessGuard;
    private final RecipeStepMapper recipeStepMapper;
    private final IngredientMapper ingredientMapper;
    private final ImageStorageService imageStorageService;
    private final FolderService folderService;
    private final MealPlanService mealPlanService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public List<RecipeUiDTO> getAll(UserEntity subject) {
        return recipeQueries.findAllViewableBy(subject).stream()
                .map(recipeMapper::toUiDTO)
                .toList();
    }

    public PageUiDTO<RecipeUiDTO> filter(RecipeFilterUiDTO filter, UserEntity user, Pageable pageable) {
        if (filter.getFolderId() != null) {
            if (filter.getFolderId().equals(OWN_RECIPES_FOLDER_ID)) {
                return getOwnRecipes(user, pageable);
            }

            FolderEntity folder = folderRepository.findById(filter.getFolderId())
                    .orElseThrow(() -> new NotFoundException("Folder with ID " + filter.getFolderId()));
            accessGuard.assertCanView(folder, user);
        }
        Page<RecipeEntity> recipeEntities = recipeQueries
                .findPageViewableMatchingFilter(filter, user, pageable);
        return PageUiDTO.from(recipeEntities.map(recipe -> toUiDTO(recipe, user)));
    }

    private PageUiDTO<RecipeUiDTO> getOwnRecipes(UserEntity user, Pageable pageable) {
        Page<RecipeEntity> recipeEntities = recipeRepository.findAllByOwner(user, pageable);
        return PageUiDTO.from(recipeEntities.map(recipe -> toUiDTO(recipe, user)));
    }

    /**
     * Search for Mate: same filter and access rules as {@link #filter}, but
     * mapped to the lean {@link RecipeSummaryAiDTO} and paginated by a fixed
     * page size, since an LLM tool call cannot sensibly construct a
     * {@link Pageable}.
     */
    public PageUiDTO<RecipeSummaryAiDTO> searchForAi(RecipeFilterUiDTO filter, UserEntity subject, int page) {
        Pageable pageable = PageRequest.of(page, AI_SEARCH_PAGE_SIZE);
        return PageUiDTO.from(recipeQueries.findPageViewableMatchingFilter(filter, subject, pageable)
                .map(recipeMapper::toSummaryAiDTO));
    }

    public List<String> getRecipeTitles(String prefix, UserEntity owner) {
        return recipeQueries.findTop50DistinctTitlesStartingWithAndLowDistanceTo(prefix, owner);
    }

    public List<RecipeUiDTO> getRecipeSuggestions(String titlePrefix, UserEntity subject) {
        return recipeQueries.findTop50StartingWithAndLowDistanceTo(titlePrefix, subject).stream()
                .map(recipeMapper::toUiDTO)
                .toList();
    }

    public boolean hasRecipes(UserEntity user) {
        return recipeRepository.existsByOwnerId(user.getId());
    }

    public Optional<RecipeUiDTO> get(Long id, UserEntity subject) {
        return recipeRepository.findById(id)
                .map(recipe -> {
                    accessGuard.assertCanView(recipe, subject);
                    return toUiDTO(recipe, subject);
                });
    }

    /**
     * Maps the recipe and reports whether the subject can modify it. Only reported to the UI,
     * which decides between update and copy, or between delete and remove from a folder.
     */
    private RecipeUiDTO toUiDTO(RecipeEntity recipe, UserEntity subject) {
        RecipeUiDTO recipeUiDTO = recipeMapper.toUiDTO(recipe);
        recipeUiDTO.setEditable(recipe.isEditableBy(subject));
        return recipeUiDTO;
    }

    public Optional<RecipeAiDTO> getForAi(Long id, UserEntity subject) {
        return recipeRepository.findById(id)
                .map(recipe -> {
                    accessGuard.assertCanView(recipe, subject);
                    return recipeMapper.toAiDTO(recipe);
                });
    }

    public Optional<RecipeUiDTO> getRandomPublic() {
        return recipeQueries.findRandomPublic().map(recipeMapper::toUiDTO);
    }

    public boolean hasPublicRecipes() {
        return recipeRepository.existsByOwnerIsNull();
    }

    @Transactional
    public RecipeUiDTO create(RecipeUiDTO recipeUiDTO, UserEntity owner) {
        return createRecipe(recipeUiDTO, owner, null);
    }

    private RecipeUiDTO createRecipe(RecipeUiDTO recipeUiDTO, UserEntity owner, @Nullable String sourceUrl) {
        RecipeEntity recipeEntity = recipeMapper.toEntity(recipeUiDTO, owner, sourceUrl);
        assertCanViewIngredients(recipeEntity, owner);
        List<IngredientEntity> customIngredients = filterCreatedCustomIngredients(recipeEntity.getIngredients());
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
        return createAll(recipes, null, null);
    }

    /**
     * Like {@link #createPublic(List)}, the images of the recipes are the reserved images of the uploader.
     */
    public List<RecipeUiDTO> createPublic(List<RecipeUiDTO> recipes, UserEntity imageUploader) {
        return createAll(recipes, null, imageUploader);
    }

    private List<RecipeUiDTO> createAll(List<RecipeUiDTO> recipes, @Nullable UserEntity owner,
                                        @Nullable UserEntity imageUploader) {
        // Map and persist one recipe after the other: mapping attaches the loaded images to the new recipe,
        // so it must be persisted before the next mapping loads images again (the query flushes the images).
        List<RecipeUiDTO> created = new ArrayList<>();
        for (RecipeUiDTO recipe : recipes) {
            RecipeEntity recipeEntity = recipeMapper.toEntity(recipe, owner, recipe.getSourceUrl(), imageUploader);
            List<IngredientEntity> customIngredients = filterCreatedCustomIngredients(recipeEntity.getIngredients());
            ingredientService.createAll(customIngredients);
            created.add(recipeMapper.toUiDTO(recipeRepository.persist(recipeEntity)));
        }
        return created;
    }

    @Transactional
    public Long createFromAi(RecipeAiDTO recipeAiDTO, UserEntity owner) {
        RecipeEntity recipeEntity = recipeMapper.toEntity(recipeAiDTO, owner);
        List<IngredientEntity> customIngredients = filterCreatedCustomIngredients(recipeEntity.getIngredients());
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

    private void assertCanViewIngredients(List<IngredientEntity> ingredients, UserEntity subject) {
        ingredients.forEach(ingredient -> accessGuard.assertCanView(ingredient, subject));
    }

    private List<IngredientEntity> filterCreatedCustomIngredients(List<RecipeIngredientEntity> recipeIngredients) {
        Stream<IngredientEntity> ingredientStream = recipeIngredients.stream()
                .map(RecipeIngredientEntity::getIngredient);
        return filterCreatedCustomIngredients(ingredientStream);
    }


    private List<IngredientEntity> filterCreatedCustomIngredients(Stream<IngredientEntity> ingredients) {
        return ingredients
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

    /**
     * Creates a new recipe of the user from the changes of the DTO, based on a recipe the user can view,
     * e.g. a public one. The original stays unchanged, but the copy replaces it in the given folder.
     * The source url of the copy links to the original.
     * The images of the original that are still part of the DTO are copied, so both recipes own their images.
     * Other image keys must be reserved images of the user, like in {@link #create}.
     */
    @Transactional
    public RecipeUiDTO copyAndModify(Long recipeId, RecipeUiDTO recipeUiDTO, Long folderId, UserEntity user) {
        RecipeEntity original = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(original, user);
        // Checked before the images are copied, so a wrong folder does not leave copies behind
        FolderEntity folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new NotFoundException("Folder with ID " + folderId));
        accessGuard.assertCanModify(folder, user);

        Set<String> originalImageKeys = original.getImages().stream()
                .map(ImageEntity::getKey)
                .collect(Collectors.toSet());
        List<String> imageKeysToCopy = recipeUiDTO.getImageKeys().stream()
                .filter(originalImageKeys::contains)
                .toList();
        Map<String, String> copiedImageKeys = imageStorageService.copyImages(imageKeysToCopy, user);
        List<String> updatedImageKeys = recipeUiDTO.getImageKeys().stream()
                .map(key -> copiedImageKeys.getOrDefault(key, key))
                .toList();
        recipeUiDTO.setImageKeys(updatedImageKeys);

        recipeUiDTO.setId(null);
        RecipeUiDTO copy = createRecipe(recipeUiDTO, user, frontendUrl + "/recipe/" + recipeId);
        folderService.removeRecipe(folderId, recipeId, user);
        folderService.addRecipe(folderId, copy.getId(), user);
        return copy;
    }

    /**
     * Deletes a recipe of the user. It is removed from the folders and meal plans of the user,
     * and its images are marked as deleted. The garbage collector removes them from the storage.
     * Recipes of others (e.g. public ones) cannot be deleted, they are only removed from a folder.
     */
    @Transactional
    public void delete(Long recipeId, UserEntity user) {
        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanModify(recipe, user);

        folderService.removeRecipeFromFolders(recipe, user);
        mealPlanService.removeRecipeFromPlans(recipeId, user);
        recipe.getImages().stream()
                .map(ImageEntity::getKey)
                .toList()
                .forEach(recipe::removeImage);
        recipeRepository.delete(recipe);
    }

    @Transactional
    public RecipeUiDTO update(
            Long recipeId,
            @Valid RecipeUiDTO recipeUiDTO, UserEntity user
    ) {
        RecipeEntity toUpdate = recipeRepository.findById(recipeId)
                .orElseThrow();
        accessGuard.assertCanModify(toUpdate, user);

        updateDetails(toUpdate, recipeUiDTO);
        List<RecipeStepEntity> steps = recipeStepMapper.toEntities(recipeUiDTO.getSteps());
        toUpdate.updateSteps(steps);
        updateIngredients(toUpdate, recipeUiDTO.getIngredients(), user);
        updateImages(toUpdate, recipeUiDTO.getImageKeys(), user);

        return recipeMapper.toUiDTO(toUpdate);
    }

    /**
     * Updates the fields of the recipe. Owner, source url and creation time stay unchanged.
     */
    private void updateDetails(RecipeEntity toUpdate, RecipeUiDTO recipeUiDTO) {
        toUpdate.setTitle(recipeUiDTO.getTitle());
        toUpdate.setDescription(recipeUiDTO.getDescription());
        toUpdate.setCookTimeInMinutes(recipeUiDTO.getCookTimeInMinutes());
        toUpdate.setDifficulty(recipeUiDTO.getDifficulty());
        toUpdate.setDiet(recipeUiDTO.getDiet());
        toUpdate.setNote(recipeUiDTO.getNote());
        toUpdate.setLanguage(recipeUiDTO.getLanguage());
        toUpdate.updateCuisines(recipeUiDTO.getCuisines());
        toUpdate.updateProperties(recipeUiDTO.getProperties());
    }

    public void updateIngredients(RecipeEntity toUpdate, List<RecipeIngredientUiDTO> recipeIngredientUiDTOS, UserEntity owner) {
        List<IngredientEntity> ingredients = recipeIngredientUiDTOS.stream()
                .map(RecipeIngredientUiDTO::getIngredient)
                .map(ingredient -> ingredientMapper.toEntity(ingredient, owner))
                .toList();
        assertCanViewIngredients(ingredients, owner);
        List<IngredientEntity> newCustomIngredients = filterCreatedCustomIngredients(ingredients.stream());
        ingredientService.createAll(newCustomIngredients);

        toUpdate.retainIngredients(new HashSet<>(ingredients));
        List<IngredientEntityWithAmount> ingredientEntitiesWithAmount =
                mergeToEntitiesWithAmount(recipeIngredientUiDTOS, ingredients);
        toUpdate.updateIngredients(ingredientEntitiesWithAmount);
    }

    private List<IngredientEntityWithAmount> mergeToEntitiesWithAmount(
            List<RecipeIngredientUiDTO> amounts,
            List<IngredientEntity> entities
    ) {
        if (amounts.size() != entities.size())
            throw new IllegalArgumentException("Both lists must have the same size");

        List<IngredientEntityWithAmount> entitiesWithAmount = new ArrayList<>();
        for (int i = 0; i < amounts.size(); i++) {
            RecipeIngredientUiDTO value = amounts.get(i);
            IngredientEntity entity = entities.get(i);
            IngredientEntityWithAmount entityWithAmount = new IngredientEntityWithAmount(
                    entity, value.getAmount(), value.getUnit()
            );
            entitiesWithAmount.add(entityWithAmount);
        }
        return entitiesWithAmount;
    }

    private void updateImages(RecipeEntity toUpdate, List<String> imageKeys, UserEntity user) {
        Set<String> newImageKeys = new HashSet<>(imageKeys);
        Map<String, ImageEntity> prevImagesByKey = toUpdate.getImages().stream()
                .collect(Collectors.toMap(
                        ImageEntity::getKey,
                        Function.identity()
                ));

        removeDeletedImages(toUpdate, newImageKeys, prevImagesByKey);
        addNewImages(toUpdate, newImageKeys, prevImagesByKey, user);
        sortImages(toUpdate, imageKeys);
    }

    private void removeDeletedImages(
            RecipeEntity toUpdate,
            Set<String> newImageKeys,
            Map<String, ImageEntity> prevImagesByKey
    ) {
        List<String> removedKeys = prevImagesByKey.keySet().stream()
                .filter(key -> !newImageKeys.contains(key))
                .toList();
        removedKeys.forEach(toUpdate::removeImage);
        prevImagesByKey.keySet().removeAll(removedKeys);
    }

    private void addNewImages(
            RecipeEntity toUpdate,
            Set<String> newImageKeys,
            Map<String, ImageEntity> prevImagesByKey,
            UserEntity user
    ) {
        List<String> newImages = new ArrayList<>(SetUtils
                .difference(newImageKeys, prevImagesByKey.keySet()));
        List<ImageEntity> newImageEntities = imageStorageService
                .loadReservedImages(newImages, user);
        toUpdate.addImages(newImageEntities);
    }

    /**
     * Sorts the images in toUpdate in the order of ordered Keys.
     * Precondition:
     * - All images with keys in orderedKeys are set active and added to toUpdate
     *
     * @param toUpdate
     * @param orderedKeys
     */
    private void sortImages(
            RecipeEntity toUpdate,
            List<String> orderedKeys
    ) {
        Map<String, Integer> positionsByKey = new HashMap<>();
        for (int position = 0; position < orderedKeys.size(); position++) {
            String key = orderedKeys.get(position);
            positionsByKey.put(key, position);
        }
        List<ImageEntity> sorted = toUpdate.releaseImages().stream()
                .sorted(Comparator.comparing(image ->
                        positionsByKey.get(image.getKey())))
                .toList();
        recipeRepository.flush(); // Updates the recipe and deletes all image references
        toUpdate.restoreImages(sorted);
    }
}
