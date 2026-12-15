package de.geckosoft.geckoshoppinglist.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Dao
public abstract class ShoppingItemDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract long insertArticle(ArticleEntity article);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract long insertItem(ShoppingItemEntity item);

    @Query("SELECT * FROM articles WHERE normalizedName = :normalized LIMIT 1")
    abstract ArticleEntity findArticle(String normalized);

    @Query("SELECT * FROM articles ORDER BY name COLLATE NOCASE")
    public abstract List<ArticleEntity> getArticles();

    @Query("SELECT shopping_items.id, articles.name, shopping_items.checked, shopping_items.pendingSync "
            + "FROM shopping_items JOIN articles ON articles.id = shopping_items.articleId "
            + "WHERE shopping_items.listId = :listId "
            + "ORDER BY shopping_items.checked, articles.name COLLATE NOCASE, shopping_items.id")
    public abstract List<ShoppingItemRow> getItems(String listId);

    @Query("UPDATE shopping_items SET checked = :checked, pendingSync = 1 WHERE id = :id")
    public abstract void setChecked(String id, boolean checked);

    @Query("UPDATE shopping_items SET checked = 0, pendingSync = 1 WHERE listId = :listId AND checked = 1")
    public abstract void resetChecked(String listId);

    @Transaction
    public boolean addItem(String listId, String name) {
        String cleaned = name.trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Artikelname darf nicht leer sein");
        }
        String normalized = cleaned.toLowerCase(Locale.ROOT);
        ArticleEntity article = findArticle(normalized);
        if (article == null) {
            article = new ArticleEntity(UUID.randomUUID().toString(), cleaned, normalized, true);
            insertArticle(article);
            article = findArticle(normalized);
        }
        return insertItem(new ShoppingItemEntity(UUID.randomUUID().toString(),
                listId, article.id, false, true)) != -1;
    }
}
