package de.geckosoft.geckoshoppinglist.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateShoppingListRequest {
    private String id;
    private String name;

    public CreateShoppingListRequest(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public CreateShoppingListRequest(String name) {
        this(null, name);
    }
}
