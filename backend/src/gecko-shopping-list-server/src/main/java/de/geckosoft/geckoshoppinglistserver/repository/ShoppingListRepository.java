package de.geckosoft.geckoshoppinglistserver.repository;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShoppingListRepository extends JpaRepository<ShoppingList, UUID> {
}
