package de.geckosoft.geckoshoppinglist.data;

import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;

public class ShoppingListMapper {
    public static ShoppingListEntity toEntity(ShoppingListResponse response) {
        return new ShoppingListEntity(response.getId(), response.getName(), response.getCreatedAt());
    }
}
