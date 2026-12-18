package de.geckosoft.geckoshoppinglist.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface ShoppingListDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertIfAbsent(ShoppingListEntity shoppingList);

    @Query("UPDATE shopping_lists SET name = :name, createdAt = :createdAt "
            + "WHERE id = :id AND pendingSync = 0")
    void updateServerList(String id, String name, String createdAt);

    @Transaction
    default void save(ShoppingListEntity shoppingList) {
        if (insertIfAbsent(shoppingList) == -1 && !shoppingList.pendingSync) {
            updateServerList(shoppingList.id, shoppingList.name, shoppingList.createdAt);
        }
    }

    @Transaction
    default void saveAll(List<ShoppingListEntity> shoppingLists) {
        for (ShoppingListEntity shoppingList : shoppingLists) {
            save(shoppingList);
        }
    }

    @Query("select * from shopping_lists order by name, id")
    List<ShoppingListEntity> getAll();

    @Query("SELECT * FROM shopping_lists WHERE pendingSync = 1 ORDER BY name, id")
    List<ShoppingListEntity> getPending();

    @Query("UPDATE shopping_lists SET pendingSync = 0, createdAt = :createdAt "
            + "WHERE id = :id AND name = :name AND pendingSync = 1")
    int confirmCreated(String id, String name, String createdAt);
}
