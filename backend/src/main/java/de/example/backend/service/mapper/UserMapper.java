package de.example.backend.service.mapper;

import de.example.backend.boundary.dto.admin.AdminUserUiDTO;
import de.example.backend.boundary.dto.ingredient.IngredientUiDTO;
import de.example.backend.boundary.dto.user.UserAccountUiDTO;
import de.example.backend.boundary.dto.user.UserUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.IngredientRepository;
import de.example.backend.service.exception.ingredient.InvalidIngredientException;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Mapper(uses = IngredientMapper.class)
public abstract class UserMapper {

    @Autowired
    private IngredientRepository ingredientRepository;

    public abstract UserUiDTO toUiDTO(UserEntity entity, @Context Language language);

    /**
     * The admin flag comes from the token (Keycloak role), not from the database.
     */
    public UserAccountUiDTO toAccountUiDTO(UserEntity entity, boolean admin) {
        UserAccountUiDTO dto = new UserAccountUiDTO();
        dto.setId(entity.getId());
        dto.setUsername(entity.getUsername());
        dto.setEmail(entity.getEmail());
        dto.setAdmin(admin);
        dto.setOnboardingCompleted(entity.isOnboardingCompleted());
        return dto;
    }

    public AdminUserUiDTO toAdminUiDTO(UserEntity entity, long recipeCount) {
        return new AdminUserUiDTO(
                entity.getId(),
                entity.getUsername(),
                entity.getEmail(),
                recipeCount,
                entity.isOnboardingCompleted());
    }

    /**
     * Applies the preferences of the DTO to an existing user.
     * The id is never taken from the DTO, it is always loaded from the token.
     */
    public void updateEntity(UserUiDTO dto, UserEntity entity) {
        entity.setDiet(dto.getDiet());
        entity.setCookingSkill(dto.getCookingSkill());
        entity.setNewsletterEnabled(dto.getNewsletterEnabled());
        entity.replacePreferredCuisines(dto.getPreferredCuisines());
        entity.replaceAllergens(dto.getAllergens());

        List<IngredientEntity> dislikedIngredients = dto.getDislikedIngredients().stream()
                .map(this::resolveDislikedIngredient)
                .toList();
        entity.replaceDislikedIngredients(dislikedIngredients);
    }

    /**
     * Disliked ingredients must be standing data. Custom ingredients are not allowed,
     * so a preference can never reference an ingredient a user is able to delete.
     */
    private IngredientEntity resolveDislikedIngredient(IngredientUiDTO dto) {
        if (dto.getId() == null) {
            throw new InvalidIngredientException("Disliked ingredient '" + dto.getName() + "' has no id.");
        }
        return ingredientRepository.findByIdAndCreatedByNull(dto.getId())
                .orElseThrow(() -> new InvalidIngredientException(
                        "Ingredient with ID " + dto.getId() + " is not a standing data ingredient."));
    }
}
