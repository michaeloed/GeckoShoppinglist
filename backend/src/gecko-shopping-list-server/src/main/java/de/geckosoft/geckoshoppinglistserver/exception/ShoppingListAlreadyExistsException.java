package de.geckosoft.geckoshoppinglistserver.exception;

public class ShoppingListAlreadyExistsException extends RuntimeException {
    public ShoppingListAlreadyExistsException(String  message) {
        super(message);
    }
}

