package de.example.backend.service.mapper;

import de.example.backend.boundary.dto.rating.RecipeRatingUiDTO;
import de.example.backend.entity.rating.RecipeRatingEntity;
import org.mapstruct.*;

@Mapper
public abstract class RecipeRatingMapper {

    public abstract void update(
            RecipeRatingUiDTO dto,
            @MappingTarget RecipeRatingEntity entity);

    @Mapping(target = "username", source = "owner.username")
    @Mapping(target = "recipeId", source = "id.recipeId")
    public abstract RecipeRatingUiDTO toUiDTO(
            RecipeRatingEntity entity);

}
