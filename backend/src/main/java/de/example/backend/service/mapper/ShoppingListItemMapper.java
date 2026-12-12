package de.example.backend.service.mapper;

import de.example.backend.boundary.dto.shoppinglist.ShoppingListItemUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.shoppinglist.ShoppingListItemEntity;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(uses = IngredientMapper.class)
public abstract class ShoppingListItemMapper {

    @Mapping(target = "name", source = "freeTextName")
    public abstract ShoppingListItemUiDTO toDTO(ShoppingListItemEntity entity, @Context Language language);
}
