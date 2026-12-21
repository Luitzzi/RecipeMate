package de.example.backend.service.exception.shoppinglist;

public class InvalidShoppingListItemException extends RuntimeException {
    public InvalidShoppingListItemException(String message) {
        super(message);
    }
}
