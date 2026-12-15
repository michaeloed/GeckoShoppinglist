package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShoppingListService {
    private final ShoppingListRepository shoppingListRepository;

    public ShoppingList create(String name){
        if (name == null || name.trim().isBlank()) {
            throw new IllegalArgumentException("Shopping list name cannot be null or blank");
        }
        ShoppingList shoppingList = new ShoppingList();
        shoppingList.setName(name.trim());
        return shoppingListRepository.save(shoppingList);
    }

    public List<ShoppingList> findAll() {
        return shoppingListRepository.findAll();
    }
}
