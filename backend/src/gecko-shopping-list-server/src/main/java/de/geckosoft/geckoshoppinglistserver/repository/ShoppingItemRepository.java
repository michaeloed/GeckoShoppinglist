package de.geckosoft.geckoshoppinglistserver.repository;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShoppingItemRepository extends JpaRepository<ShoppingItem, UUID> {
    Optional<ShoppingItem> findByShoppingList_IdAndArticle_Id(UUID shoppingListId, UUID articleId);
    List<ShoppingItem> findByShoppingList_Id(UUID shoppingListId);
}
