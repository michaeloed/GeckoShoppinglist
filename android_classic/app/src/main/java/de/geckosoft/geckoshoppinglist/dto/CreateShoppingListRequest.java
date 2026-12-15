package de.geckosoft.geckoshoppinglist.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CreateShoppingListRequest {
    private String name;
}
