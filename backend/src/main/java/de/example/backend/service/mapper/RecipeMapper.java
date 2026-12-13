package de.example.backend.service.mapper;

import de.example.backend.boundary.dto.recipe.*;
import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeSummaryAiDTO;
import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.recipe.*;
import de.example.backend.service.image_storage.ImageStorageService;
import jakarta.annotation.Nullable;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.function.Function;

@Mapper(uses = {
        RecipeIngredientMapper.class,
        RecipeStepMapper.class,
})
public abstract class RecipeMapper {

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private IngredientMapper ingredientMapper;

    @Autowired
    private RecipeStepMapper recipeStepMapper;

    public RecipeUiDTO toUiDTO(RecipeEntity entity) {
        return toUiDTO(entity, entity.getLanguage());
    }

    public RecipeAiDTO toAiDTO(RecipeEntity entity) {
        return toAiDTO(entity, entity.getLanguage());
    }

    @Mapping(target = "imageKeys", source = "images")
    protected abstract RecipeUiDTO toUiDTO(RecipeEntity entity, @Context Language language);

    // Image keys are only for new images, existing ones can not be reused
    @Mapping(target = "imageKeys", ignore = true)
    protected abstract RecipeAiDTO toAiDTO(RecipeEntity entity, @Context Language language);

    public abstract RecipeSummaryAiDTO toSummaryAiDTO(RecipeEntity entity);

    /**
     * Maps a RecipeUiDTO to a RecipeEntity
     * Important aspects:
     * - Owner must be loaded from the token
     * - SourceUrl should only be managed by the backend.
     */
    public RecipeEntity toEntity(RecipeUiDTO dto, @Nullable UserEntity owner, @Nullable String existingSourceUrl) {
        return toEntity(dto, owner, existingSourceUrl, owner);
    }

    /**
     * @param imageUploader User that uploaded the images of the DTO. Differs from the owner for public recipes
     *                      (owner = null), whose images are uploaded by a user.
     */
    public RecipeEntity toEntity(RecipeUiDTO dto, @Nullable UserEntity owner, @Nullable String existingSourceUrl,
                                 @Nullable UserEntity imageUploader) {
        RecipeEntity recipeEntity = toCommonEntity(dto, owner);
        recipeEntity.setId(dto.getId());
        addIngredients(recipeEntity, dto.getIngredients(),
                ingredient -> ingredientMapper.toEntity(ingredient.getIngredient(), owner));
        recipeEntity.setSourceUrl(existingSourceUrl);
        List<ImageEntity> images = imageStorageService.loadReservedImages(dto.getImageKeys(), imageUploader);
        recipeEntity.setImages(images);
        return recipeEntity;
    }

    /**
     * Maps a RecipeAiDTO to a new RecipeEntity
     */
    public RecipeEntity toEntity(RecipeAiDTO dto, UserEntity owner) {
        RecipeEntity recipeEntity = toCommonEntity(dto, owner);
        addIngredients(recipeEntity, dto.getIngredients(),
                ingredient -> ingredientMapper.toEntity(ingredient.getName(), owner));
        recipeEntity.setSourceUrl(dto.getSourceUrl());
        List<ImageEntity> images = imageStorageService.loadReservedImages(dto.getImageKeys(), owner);
        recipeEntity.setImages(images);
        return recipeEntity;
    }

    protected List<String> getImageKeys(List<ImageEntity> images) {
        return images.stream()
                .map(ImageEntity::getKey)
                .toList();
    }

    /**
     * Maps the shared fields from a RecipeDTO.
     */
    private RecipeEntity toCommonEntity(RecipeDTO dto, @Nullable UserEntity owner) {
        RecipeEntity recipeEntity = new RecipeEntity();
        addSteps(recipeEntity, dto.getSteps());
        recipeEntity.addCuisines(dto.getCuisines());
        recipeEntity.addProperties(dto.getProperties());

        recipeEntity.setOwner(owner);
        recipeEntity.setTitle(dto.getTitle());
        recipeEntity.setDescription(dto.getDescription());
        recipeEntity.setCookTimeInMinutes(dto.getCookTimeInMinutes());
        recipeEntity.setDifficulty(dto.getDifficulty());
        recipeEntity.setDiet(dto.getDiet());
        recipeEntity.setNote(dto.getNote());
        recipeEntity.setLanguage(dto.getLanguage());
        return recipeEntity;
    }

    private <T extends RecipeIngredientDTO> void addIngredients(
            RecipeEntity recipeEntity,
            List<T> recipeIngredientDTOs,
            Function<T, IngredientEntity> resolveIngredient) {
        int position = 0;
        for (T recipeIngredientDTO : recipeIngredientDTOs) {
            recipeEntity.addIngredient(
                    resolveIngredient.apply(recipeIngredientDTO),
                    recipeIngredientDTO.getAmount(),
                    recipeIngredientDTO.getUnit(),
                    position);
            position++;
        }
    }

    private void addSteps(
            RecipeEntity recipeEntity,
            List<RecipeStepDTO> stepDTOs) {
        int position = 0;
        for (RecipeStepDTO stepDTO : stepDTOs) {
            RecipeStepEntity stepEntity = recipeStepMapper.toEntity(stepDTO);
            recipeEntity.addStep(stepEntity, position);
            position++;
        }
    }
}
