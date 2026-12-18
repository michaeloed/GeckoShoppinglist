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
    public enum RenameResult { SAVED, DUPLICATE, NOT_FOUND }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract long insertArticle(ArticleEntity article);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract long insertItem(ShoppingItemEntity item);

    @Query("SELECT * FROM articles WHERE normalizedName = :normalized AND deleted = 0 LIMIT 1")
    abstract ArticleEntity findArticle(String normalized);

    @Query("SELECT * FROM articles WHERE id = :id AND deleted = 0 LIMIT 1")
    abstract ArticleEntity findArticleById(String id);

    @Query("SELECT * FROM articles WHERE deleted = 0 ORDER BY name COLLATE NOCASE")
    public abstract List<ArticleEntity> getArticles();

    @Query("SELECT COUNT(*) FROM articles WHERE normalizedName = :normalized AND deleted = 0 AND id != :id")
    abstract int countOtherArticles(String normalized, String id);

    @Query("UPDATE articles SET name = :name, normalizedName = :normalized, pendingSync = 1 WHERE id = :id AND deleted = 0")
    abstract int updateArticle(String id, String name, String normalized);

    @Query("UPDATE shopping_items SET deleted = 1, pendingSync = 1 WHERE articleId = :id AND deleted = 0")
    abstract void markArticleItemsDeleted(String id);

    @Query("UPDATE articles SET deleted = 1, pendingSync = 1, normalizedName = :tombstoneName WHERE id = :id AND deleted = 0")
    abstract int markArticleDeleted(String id, String tombstoneName);

    @Transaction
    public boolean createArticle(String name) {
        String cleaned = cleanName(name);
        String normalized = cleaned.toLowerCase(Locale.ROOT);
        if (findArticle(normalized) != null) {
            return false;
        }
        return insertArticle(new ArticleEntity(UUID.randomUUID().toString(),
                cleaned, normalized, true)) != -1;
    }

    @Transaction
    public RenameResult renameArticle(String id, String name) {
        String cleaned = cleanName(name);
        String normalized = cleaned.toLowerCase(Locale.ROOT);
        if (findArticleById(id) == null) {
            return RenameResult.NOT_FOUND;
        }
        if (countOtherArticles(normalized, id) > 0) {
            return RenameResult.DUPLICATE;
        }
        return updateArticle(id, cleaned, normalized) == 1
                ? RenameResult.SAVED : RenameResult.NOT_FOUND;
    }

    @Transaction
    public boolean deleteArticle(String id) {
        int changed = markArticleDeleted(id, Character.toString((char) 0) + id);
        if (changed == 1) {
            markArticleItemsDeleted(id);
        }
        return changed == 1;
    }

    private static String cleanName(String name) {
        String cleaned = name.trim();
        if (cleaned.isEmpty() || cleaned.indexOf((char) 0) >= 0) {
            throw new IllegalArgumentException("Ungültiger Artikelname");
        }
        return cleaned;
    }

    @Query("SELECT shopping_items.id, articles.name, shopping_items.checked, shopping_items.pendingSync "
            + "FROM shopping_items JOIN articles ON articles.id = shopping_items.articleId "
            + "WHERE shopping_items.listId = :listId AND shopping_items.deleted = 0 AND articles.deleted = 0 "
            + "ORDER BY shopping_items.checked, articles.name COLLATE NOCASE, shopping_items.id")
    public abstract List<ShoppingItemRow> getItems(String listId);

    @Query("UPDATE shopping_items SET checked = :checked, pendingSync = 1 WHERE id = :id AND deleted = 0")
    public abstract void setChecked(String id, boolean checked);

    @Query("UPDATE shopping_items SET checked = 0, pendingSync = 1 WHERE listId = :listId AND checked = 1 AND deleted = 0")
    public abstract void resetChecked(String listId);

    @Transaction
    public boolean addItem(String listId, String name) {
        String cleaned = cleanName(name);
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
