package de.example.backend.service;

import java.util.Optional;

import de.example.backend.boundary.dto.PageUiDTO;
import de.example.backend.boundary.dto.rating.RecipeRatingUiDTO;
import de.example.backend.entity.rating.RecipeRatingEntity;
import de.example.backend.entity.rating.RecipeRatingEntity.RecipeRatingId;
import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.RecipeRatingRepository;
import de.example.backend.repository.RecipeRepository;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.mapper.RecipeRatingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeRatingService {

    private final RecipeRatingMapper mapper;
    private final RecipeRatingRepository repository;
    private final RecipeRepository recipeRepository;

    private final AccessGuard accessGuard;

    @Transactional(readOnly = true)
    public PageUiDTO<RecipeRatingUiDTO> getPage(Long recipeId, UserEntity subject, Pageable pageable) {
        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, subject);

        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageUiDTO.from(repository.findAllByRecipeIdOrderByDateDescIdOwnerIdAsc(recipeId, unsorted)
                .map(mapper::toUiDTO));
    }

    @Transactional(readOnly = true)
    public Optional<RecipeRatingUiDTO> get(Long recipeId, UserEntity owner) {
        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, owner);

        return repository.findById(new RecipeRatingId(recipeId, owner.getId()))
                .map(mapper::toUiDTO);
    }

    @Transactional
    public RecipeRatingUiDTO createOrUpdateRating(Long recipeId, RecipeRatingUiDTO dto, UserEntity owner) {
        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, owner);

        Optional<RecipeRatingEntity> existing = repository.findById(new RecipeRatingId(recipeId, owner.getId()));
        RecipeRatingEntity rating = existing.orElseGet(() -> new RecipeRatingEntity(recipe, owner));
        mapper.update(dto, rating);
        if (existing.isEmpty()) {
            repository.persist(rating);
        }

        return mapper.toUiDTO(rating);
    }

    /**
     * @return The deleted rating, empty if the owner has not rated the recipe
     */
    @Transactional
    public Optional<RecipeRatingUiDTO> delete(Long recipeId, UserEntity owner) {
        RecipeEntity recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Recipe with ID " + recipeId));
        accessGuard.assertCanView(recipe, owner);

        return repository.findById(new RecipeRatingId(recipeId, owner.getId()))
                .map(rating -> {
                    RecipeRatingUiDTO deleted = mapper.toUiDTO(rating);
                    repository.delete(rating);
                    return deleted;
                });
    }

}
