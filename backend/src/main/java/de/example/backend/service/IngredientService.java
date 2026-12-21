package de.example.backend.service;

import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.entity.ingredient.IngredientType;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.IngredientRepository;
import de.example.backend.repository.query.IngredientQueries;
import de.example.backend.service.mapper.IngredientMapper;
import de.example.backend.service.util.StandingDataCsvReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngredientService {

    private final IngredientRepository ingredientRepository;
    private final IngredientQueries ingredientQueries;

    private final IngredientMapper ingredientMapper;

    public boolean doesIngredientsExist() {
        return ingredientRepository.count() != 0;
    }

    /**
     * Get all standing data ingredients and the user's custom ingredients
     */
    public List<IngredientUiDTO> getAllWithCustomCreated(UserEntity subject, Language language) {
        List<IngredientEntity> ingredients = ingredientQueries.findAllViewableBy(subject);
        return ingredients.stream()
                .map(ingredient -> ingredientMapper.toDTO(ingredient, language))
                .sorted(Comparator.comparing(IngredientUiDTO::getName))
                .toList();
    }

    public List<IngredientUiDTO> getStandingDataIngredients(Language language) {
        return ingredientRepository.findAllByCreatedByNull().stream()
                .map(ingredient -> ingredientMapper.toDTO(ingredient, language))
                .sorted(Comparator.comparing(IngredientUiDTO::getName))
                .toList();
    }

    public IngredientEntity getStandingDataByEnglishName(String englishName) {
        return ingredientQueries.getStandingDataByEnglishName(englishName)
                .orElseThrow();
    }

    public Collection<IngredientEntity> createAll(List<IngredientEntity> ingredients) {
        return ingredientRepository.persistAll(ingredients);
    }

    public int importStandingDataIngredients(Resource ingredientsCsv) {
        List<IngredientEntity> ingredients = StandingDataCsvReader.readRows(ingredientsCsv, 3).stream()
                .map(this::toStandingDataIngredient)
                .toList();
        createAll(ingredients);
        return ingredients.size();
    }

    private IngredientEntity toStandingDataIngredient(String[] columns) {
        IngredientEntity ingredient = new IngredientEntity();
        ingredient.putTranslation(Language.EN, columns[0]);
        ingredient.putTranslation(Language.DE, columns[1]);
        ingredient.setType(IngredientType.valueOf(columns[2]));
        return ingredient;
    }

    /**
     * Deletes the custom ingredients of the user (account deletion).
     * Custom ingredients are only visible to their creator, so only the user's own recipes used them.
     * Delete those recipes first.
     */
    @Transactional
    public void deleteAllCustomOf(UserEntity user) {
        List<IngredientEntity> customIngredients = ingredientRepository.findAllByCreatedBy(user);
        ingredientRepository.deleteAll(customIngredients);
        log.info("Deleted {} custom ingredients of user {}", customIngredients.size(), user.getId());
    }
}
