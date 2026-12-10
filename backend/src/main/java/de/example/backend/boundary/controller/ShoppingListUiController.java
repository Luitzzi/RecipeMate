package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.shoppinglist.ShoppingListItemUiDTO;
import de.example.backend.boundary.dto.shoppinglist.ShoppingListUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.ShoppingListService;
import de.example.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shopping-list")
@RequiredArgsConstructor
@Tag(name = "Shopping list", description = "Add, update and remove items on the user's shopping list")
public class ShoppingListUiController {

    private final ShoppingListService shoppingListService;

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Get the current user's shopping list")
    public ShoppingListUiDTO get(@RequestParam Language language) {
        UserEntity subject = userService.getCurrentUser();
        return shoppingListService.get(subject, language);
    }

    @PostMapping("/items")
    @Operation(summary = "Add items (ingredients or free text). Equal items with the same unit are merged")
    public ShoppingListUiDTO addItems(
            @RequestBody List<@Valid @NotNull ShoppingListItemUiDTO> items,
            @RequestParam Language language) {
        UserEntity subject = userService.getCurrentUser();
        return shoppingListService.addItems(items, subject, language);
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Update amount, unit and checked of an item")
    public ResponseEntity<Void> updateItem(
            @PathVariable Long itemId,
            @RequestBody @Valid ShoppingListItemUiDTO item) {
        UserEntity subject = userService.getCurrentUser();
        shoppingListService.updateItem(itemId, item, subject);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Remove an item")
    public ResponseEntity<Void> removeItem(@PathVariable Long itemId) {
        UserEntity subject = userService.getCurrentUser();
        shoppingListService.removeItem(itemId, subject);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/items/checked")
    @Operation(summary = "Remove all checked items")
    public ResponseEntity<Void> removeCheckedItems() {
        UserEntity subject = userService.getCurrentUser();
        shoppingListService.removeCheckedItems(subject);
        return ResponseEntity.noContent().build();
    }
}
