package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.exception.ShoppingListAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShoppingListService {
    private final ShoppingListRepository shoppingListRepository;

    public ShoppingList create(String name){
        return create(null, name);
    }

    public ShoppingList create(UUID id, String name) {
        if (name == null || name.trim().isBlank()) {
            throw new IllegalArgumentException("Shopping list name cannot be null or blank");
        }

        String trimmedName = name.trim();
        if (id != null) {
            Optional<ShoppingList> existingList = shoppingListRepository.findById(id);
            if (existingList.isPresent()) {
                ShoppingList list = existingList.get();
                if (!list.getName().equals(trimmedName)) {
                    throw new ShoppingListAlreadyExistsException("Shopping list with id " + id + " already exists with a different name: " + list.getName());
                }
                return list;
            }
        }

        ShoppingList shoppingList = new ShoppingList();
        shoppingList.setId(id != null ? id : UUID.randomUUID());
        shoppingList.setName(name.trim());
        return shoppingListRepository.save(shoppingList);
    }

    public List<ShoppingList> findAll() {
        return shoppingListRepository.findAll();
    }
}
