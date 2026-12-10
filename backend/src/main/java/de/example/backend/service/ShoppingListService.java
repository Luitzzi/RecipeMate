package de.example.backend.service;

import de.example.backend.boundary.dto.shoppinglist.ShoppingListItemUiDTO;
import de.example.backend.boundary.dto.shoppinglist.ShoppingListUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.ingredient.IngredientEntity;
import de.example.backend.entity.shoppinglist.ShoppingListEntity;
import de.example.backend.entity.shoppinglist.ShoppingListItemEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.IngredientRepository;
import de.example.backend.repository.ShoppingListRepository;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.shoppinglist.InvalidShoppingListItemException;
import de.example.backend.service.mapper.ShoppingListMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Every user has at most one shopping list. It is always loaded by its owner,
 * so items of other users are never found.
 */
@Service
@RequiredArgsConstructor
public class ShoppingListService {

    private final ShoppingListMapper shoppingListMapper;

    private final ShoppingListRepository shoppingListRepository;

    private final IngredientRepository ingredientRepository;

    private final AccessGuard accessGuard;

    /**
     * Only reads: the list is empty until the first item is added.
     */
    @Transactional(readOnly = true)
    public ShoppingListUiDTO get(UserEntity subject, Language language) {
        return shoppingListRepository.findByOwner(subject)
                .map(shoppingList -> shoppingListMapper.toDTO(shoppingList, language))
                .orElseGet(ShoppingListUiDTO::new);
    }

    /**
     * Adds all items or, if one of them is invalid, none.
     */
    @Transactional
    public ShoppingListUiDTO addItems(List<ShoppingListItemUiDTO> items, UserEntity subject, Language language) {
        ShoppingListEntity shoppingList = shoppingListRepository.findByOwner(subject)
                .orElseGet(() -> shoppingListRepository.persist(new ShoppingListEntity(subject)));

        items.forEach(item -> addItem(shoppingList, item, subject));

        shoppingListRepository.flush(); // Assigns the IDs of the new items
        return shoppingListMapper.toDTO(shoppingList, language);
    }

    @Transactional
    public void updateItem(Long itemId, ShoppingListItemUiDTO dto, UserEntity subject) {
        ShoppingListItemEntity item = loadItem(itemId, subject);
        item.setAmount(dto.getAmount());
        item.setUnit(dto.getUnit());
        item.setChecked(dto.isChecked());
    }

    @Transactional
    public void removeItem(Long itemId, UserEntity subject) {
        ShoppingListItemEntity item = loadItem(itemId, subject);
        item.getShoppingList().removeItem(item);
    }

    @Transactional
    public void removeCheckedItems(UserEntity subject) {
        shoppingListRepository.findByOwner(subject)
                .ifPresent(ShoppingListEntity::removeCheckedItems);
    }

    private void addItem(ShoppingListEntity shoppingList, ShoppingListItemUiDTO item, UserEntity subject) {
        boolean hasIngredient = item.getIngredient() != null;
        boolean hasName = item.getName() != null && !item.getName().isBlank();
        if (hasIngredient == hasName)
            throw new InvalidShoppingListItemException("Exactly one of ingredient or name must be set");

        if (hasIngredient) {
            IngredientEntity ingredient = loadIngredient(item.getIngredient().getId(), subject);
            shoppingList.addIngredientItem(ingredient, item.getAmount(), item.getUnit());
        } else {
            shoppingList.addFreeTextItem(item.getName(), item.getAmount(), item.getUnit());
        }
    }

    private IngredientEntity loadIngredient(Long ingredientId, UserEntity subject) {
        if (ingredientId == null)
            throw new InvalidShoppingListItemException("The ingredient must have an ID, use the name for free text");

        IngredientEntity ingredient = ingredientRepository.findById(ingredientId)
                .orElseThrow(() -> new NotFoundException("Ingredient with ID " + ingredientId));
        accessGuard.assertCanView(ingredient, subject);
        return ingredient;
    }

    private ShoppingListItemEntity loadItem(Long itemId, UserEntity subject) {
        return shoppingListRepository.findByOwner(subject)
                .flatMap(shoppingList -> shoppingList.findItem(itemId))
                .orElseThrow(() -> new NotFoundException("Shopping list item with ID " + itemId));
    }
}
